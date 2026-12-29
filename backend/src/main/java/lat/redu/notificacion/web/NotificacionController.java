package lat.redu.notificacion.web;

import java.time.Instant;
import java.util.Map;
import lat.redu.compartido.errores.ReduException;
import lat.redu.compartido.web.Pagina;
import lat.redu.compartido.web.UsuarioActual;
import lat.redu.notificacion.internal.Notificacion;
import lat.redu.notificacion.internal.NotificacionRepository;
import lat.redu.notificacion.internal.TipoNotificacion;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notificaciones")
@RequiredArgsConstructor
class NotificacionController {
    private final NotificacionRepository repositorio;

    record NotificacionVista(Long id, TipoNotificacion tipo, String mensaje, Long publicacionId, boolean leida, Instant creadaEn) {
        static NotificacionVista de(Notificacion n) {
            return new NotificacionVista(n.getId(), n.getTipo(), n.getMensaje(), n.getPublicacionId(), n.isLeida(), n.getCreadaEn());
        }
    }

    @GetMapping
    Pagina<NotificacionVista> listar(@RequestParam(defaultValue = "false") boolean soloSinLeer,
                                     @RequestParam(defaultValue = "0") int pagina,
                                     @RequestParam(defaultValue = "20") int tamano, UsuarioActual yo) {
        var orden = Sort.by(Sort.Direction.DESC, "creadaEn", "id");
        return Pagina.de(repositorio.listar(yo.id(), soloSinLeer, Pagina.pedir(pagina, tamano, orden)), NotificacionVista::de);
    }

    @GetMapping("/sin-leer")
    Map<String, Long> sinLeer(UsuarioActual yo) {
        return Map.of("total", repositorio.countByUsuarioIdAndLeidaFalse(yo.id()));
    }

    @PutMapping("/{id}/leida")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void marcarLeida(@PathVariable Long id, UsuarioActual yo) {
        if (repositorio.marcarLeida(id, yo.id()) == 0) throw ReduException.noEncontrado("Esa notificación no existe.");
    }

    @PutMapping("/leidas")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void marcarTodas(UsuarioActual yo) {
        repositorio.marcarTodas(yo.id());
    }
}
