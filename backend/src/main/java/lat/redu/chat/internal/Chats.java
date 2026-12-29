package lat.redu.chat.internal;

import java.util.List;
import java.util.Map;
import lat.redu.compartido.errores.ReduException;
import lat.redu.tiemporeal.AvisoTiempoReal;
import lat.redu.usuario.Usuarios;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class Chats {
    private final ConversacionRepository conversaciones;
    private final MensajeRepository mensajes;
    private final Usuarios usuarios;
    private final ApplicationEventPublisher eventos;

    /** Devuelve la conversación de la pareja y la crea la primera vez. */
    @Transactional
    public Conversacion abrir(Long yo, Long otro) {
        if (yo.equals(otro)) throw ReduException.invalido("No puedes chatear contigo.");
        usuarios.obtener(otro);
        long a = Math.min(yo, otro);
        long b = Math.max(yo, otro);
        conversaciones.crearSiNoExiste(a, b);
        return conversaciones.findByUsuarioAIdAndUsuarioBId(a, b).orElseThrow();
    }

    /** A quien no participa se le responde igual que si la conversación no existiera. */
    public Conversacion obtener(Long yo, Long id) {
        return conversaciones.findById(id).filter(c -> c.participa(yo))
                .orElseThrow(() -> ReduException.noEncontrado("No encontramos esa conversación."));
    }

    /** Del más reciente al más antiguo. */
    public List<Mensaje> mensajes(Long yo, Long id, Long antesDe, int limite) {
        obtener(yo, id);
        return mensajes.findByConversacionIdAndIdLessThanOrderByIdDesc(id,
                antesDe == null ? Long.MAX_VALUE : antesDe, Limit.of(Math.clamp(limite, 1, 100)));
    }

    @Transactional
    public Mensaje enviar(Long yo, Long id, String contenido) {
        var otro = obtener(yo, id).otro(yo);
        var mensaje = mensajes.save(new Mensaje(id, yo, contenido));
        // También a mis otras pestañas y dispositivos.
        for (Long destino : List.of(otro.getId(), yo)) {
            eventos.publishEvent(new AvisoTiempoReal(destino, AvisoTiempoReal.Tipo.MENSAJE,
                    Map.of("conversacionId", id, "mensajeId", mensaje.getId())));
        }
        return mensaje;
    }

    @Transactional
    public void marcarLeido(Long yo, Long id) {
        obtener(yo, id);
        conversaciones.marcarLeido(id, yo, mensajes.ultimoId(id));
    }
}
