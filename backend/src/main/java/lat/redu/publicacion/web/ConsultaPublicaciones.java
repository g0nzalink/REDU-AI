package lat.redu.publicacion.web;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import lat.redu.club.ClubResumen;
import lat.redu.club.Clubes;
import lat.redu.compartido.web.Pagina;
import lat.redu.compartido.web.UsuarioActual;
import lat.redu.publicacion.internal.Evento;
import lat.redu.publicacion.internal.Filtros;
import lat.redu.publicacion.internal.Proyecto;
import lat.redu.publicacion.internal.Publicacion;
import lat.redu.publicacion.internal.Publicaciones;
import lat.redu.publicacion.internal.Reacciones;
import lat.redu.usuario.UsuarioResumen;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Convierte publicaciones en vistas, cargando los contadores de toda la página de una vez. */
@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
class ConsultaPublicaciones {
    private final Publicaciones publicaciones;
    private final Reacciones reacciones;
    private final Clubes clubes;
    private final Clock reloj;

    Pagina<PublicacionVista> buscar(Filtros filtros, int pagina, int tamano, UsuarioActual yo) {
        var orden = filtros.cuando() == null ? Sort.by(Sort.Direction.DESC, "publicadaEn", "id") : Sort.unsorted();
        var page = publicaciones.buscar(filtros, yo, Pagina.pedir(pagina, tamano, orden));
        return Pagina.de(page, vistas(page.getContent(), yo));
    }

    PublicacionVista ver(Long id, UsuarioActual yo) {
        return vistas(List.of(publicaciones.obtener(id, yo)), yo).getFirst();
    }

    List<PublicacionVista> proximos(int limite, UsuarioActual yo) {
        return vistas(publicaciones.proximos(limite), yo);
    }

    List<PublicacionVista> agenda(LocalDate desde, LocalDate hasta, UsuarioActual yo) {
        return vistas(publicaciones.agenda(yo.id(), desde, hasta), yo);
    }

    private List<PublicacionVista> vistas(List<? extends Publicacion> lista, UsuarioActual yo) {
        if (lista.isEmpty()) return List.of();
        var metricas = reacciones.metricas(lista.stream().map(Publicacion::getId).toList(), yo.id()).stream()
                .collect(Collectors.toMap(Reacciones.Metricas::getId, Function.identity()));
        var dirijo = clubes.dirigidosPor(yo.id());
        var hoy = LocalDate.now(reloj);
        return lista.stream().map(p -> {
            var m = metricas.get(p.getId());
            boolean edito = p instanceof Evento e ? yo.esAdmin() || dirijo.contains(e.getClub().getId()) : p.esDe(yo.id());
            return new PublicacionVista(p.getId(),
                    p instanceof Evento ? Filtros.Tipo.EVENTO : Filtros.Tipo.PROYECTO,
                    p.getTitulo(), p.getDescripcion(), p.getImagenUrl(), List.copyOf(p.getEtiquetas()),
                    p.getPublicadaEn(), p.getModificadaEn(), UsuarioResumen.de(p.getAutor()),
                    m.getMeGusta(), m.getMio() > 0, m.getComentarios(), edito, edito || yo.esAdmin(),
                    p instanceof Evento e ? new PublicacionVista.DatosEvento(ClubResumen.de(e.getClub()),
                            e.getFecha(), e.getLugar(), m.getAsistentes(), m.getAsisto() > 0) : null,
                    p instanceof Proyecto y ? new PublicacionVista.DatosProyecto(y.getCapacidad(), y.estadoAl(hoy), y.getCierre(), y.getRevision(), y.getMotivoRechazo()) : null);
        }).toList();
    }
}
