package lat.redu.tiemporeal.web;

import lat.redu.compartido.web.UsuarioActual;
import lat.redu.tiemporeal.internal.Conexiones;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequiredArgsConstructor
class TiempoRealController {
    private final Conexiones conexiones;

    @GetMapping(path = "/api/v1/tiempo-real", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    SseEmitter conectar(UsuarioActual yo) {
        return conexiones.abrir(yo.id());
    }
}
