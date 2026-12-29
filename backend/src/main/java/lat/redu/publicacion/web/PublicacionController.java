package lat.redu.publicacion.web;

import java.util.List;
import lat.redu.compartido.web.Pagina;
import lat.redu.compartido.web.UsuarioActual;
import lat.redu.publicacion.Etiqueta;
import lat.redu.publicacion.internal.EstadoProyecto;
import lat.redu.publicacion.internal.Filtros;
import lat.redu.publicacion.internal.Publicaciones;
import lat.redu.publicacion.internal.Reacciones;
import lat.redu.publicacion.internal.Revision;
import lat.redu.usuario.UsuarioResumen;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Lo que eventos y proyectos comparten. */
@RestController
@RequestMapping("/api/v1/publicaciones")
@RequiredArgsConstructor
class PublicacionController {
    private final Publicaciones publicaciones;
    private final ConsultaPublicaciones consulta;
    private final Reacciones reacciones;

    @GetMapping
    Pagina<PublicacionVista> buscar(@RequestParam(required = false) Filtros.Tipo tipo,
                                    @RequestParam(required = false) String q,
                                    @RequestParam(required = false) Etiqueta etiqueta,
                                    @RequestParam(required = false) Long autorId,
                                    @RequestParam(required = false) Long clubId,
                                    @RequestParam(required = false) EstadoProyecto estado,
                                    @RequestParam(required = false) Filtros.Cuando cuando,
                                    @RequestParam(required = false) Revision revision,
                                    @RequestParam(defaultValue = "0") int pagina,
                                    @RequestParam(defaultValue = "10") int tamano,
                                    UsuarioActual yo) {
        return consulta.buscar(new Filtros(tipo, q, etiqueta, autorId, clubId, estado, cuando, revision), pagina, tamano, yo);
    }

    @GetMapping("/{id}")
    PublicacionVista ver(@PathVariable Long id, UsuarioActual yo) {
        return consulta.ver(id, yo);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void eliminar(@PathVariable Long id, UsuarioActual yo) {
        publicaciones.eliminar(yo, id);
    }

    @GetMapping("/{id}/me-gusta")
    List<UsuarioResumen> quienes(@PathVariable Long id, UsuarioActual yo) {
        publicaciones.obtener(id, yo);
        return reacciones.quienesDieronMeGusta(id).stream().map(UsuarioResumen::de).toList();
    }

    @PutMapping("/{id}/me-gusta")
    PublicacionVista darMeGusta(@PathVariable Long id, UsuarioActual yo) {
        publicaciones.meGusta(yo, id, true);
        return consulta.ver(id, yo);
    }

    @DeleteMapping("/{id}/me-gusta")
    PublicacionVista quitarMeGusta(@PathVariable Long id, UsuarioActual yo) {
        publicaciones.meGusta(yo, id, false);
        return consulta.ver(id, yo);
    }
}
