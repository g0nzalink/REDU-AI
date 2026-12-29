package lat.redu.tiemporeal.internal;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import lat.redu.tiemporeal.AvisoTiempoReal;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** Conexiones abiertas en esta instancia. Con varias réplicas haría falta un canal común (p. ej. LISTEN/NOTIFY). */
@Component
public class Conexiones {
    private static final Duration VIDA = Duration.ofMinutes(30);
    private final Map<Long, Set<SseEmitter>> porUsuario = new ConcurrentHashMap<>();

    public SseEmitter abrir(Long usuarioId) {
        var emisor = new SseEmitter(VIDA.toMillis());
        porUsuario.compute(usuarioId, (id, actuales) -> {
            var conjunto = actuales == null ? ConcurrentHashMap.<SseEmitter>newKeySet() : actuales;
            conjunto.add(emisor);
            return conjunto;
        });
        emisor.onCompletion(() -> cerrar(usuarioId, emisor));
        emisor.onTimeout(emisor::complete);
        emisor.onError(e -> cerrar(usuarioId, emisor));
        enviar(usuarioId, emisor, SseEmitter.event().comment("conectado"));
        return emisor;
    }

    @Async
    @TransactionalEventListener
    public void entregar(AvisoTiempoReal aviso) {
        porUsuario.getOrDefault(aviso.usuarioId(), Set.of()).forEach(emisor -> enviar(aviso.usuarioId(), emisor,
                SseEmitter.event().name(aviso.tipo().name().toLowerCase()).data(aviso.datos())));
    }

    /** Mantiene viva la conexión a través de proxies y descarta a los clientes que ya se fueron. */
    @Scheduled(fixedRate = 25_000)
    void latido() {
        porUsuario.forEach((id, emisores) ->
                emisores.forEach(e -> enviar(id, e, SseEmitter.event().comment("latido"))));
    }

    private void enviar(Long usuarioId, SseEmitter emisor, SseEmitter.SseEventBuilder evento) {
        try {
            emisor.send(evento);
        } catch (IOException | IllegalStateException e) {
            cerrar(usuarioId, emisor);
        }
    }

    private void cerrar(Long usuarioId, SseEmitter emisor) {
        porUsuario.computeIfPresent(usuarioId, (id, actuales) -> {
            actuales.remove(emisor);
            return actuales.isEmpty() ? null : actuales;
        });
    }
}
