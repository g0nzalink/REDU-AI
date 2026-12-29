package lat.redu.publicacion.web;

import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import lat.redu.club.Clubes;
import lat.redu.club.Relacion;
import lat.redu.compartido.web.Pagina;
import lat.redu.compartido.web.UsuarioActual;
import lat.redu.publicacion.internal.Comentario;
import lat.redu.publicacion.internal.ComentarioRepository;
import lat.redu.publicacion.internal.Evento;
import lat.redu.publicacion.internal.Publicacion;
import lat.redu.publicacion.internal.Publicaciones;
import lat.redu.usuario.UsuarioResumen;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/publicaciones/{id}/comentarios")
@RequiredArgsConstructor
class ComentarioController {
    private final Publicaciones publicaciones;
    private final ComentarioRepository comentarios;
    private final Clubes clubes;

    /** {@code cargo} es la insignia del autor en el club que organiza (null en proyectos o sin cargo). */
    record ComentarioVista(Long id, String contenido, Instant creadoEn, UsuarioResumen autor, Relacion cargo) {}

    @GetMapping
    @Transactional(readOnly = true)
    public Pagina<ComentarioVista> listar(@PathVariable Long id, @RequestParam(defaultValue = "0") int pagina,
                                          @RequestParam(defaultValue = "20") int tamano, UsuarioActual yo) {
        var publicacion = publicaciones.obtener(id, yo);
        var page = comentarios.findByPublicacionId(id,
                Pagina.pedir(pagina, tamano, Sort.by(Sort.Direction.DESC, "creadoEn", "id")));
        var cargos = cargos(publicacion, page.getContent());
        return Pagina.de(page, c -> vista(c, cargos));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public ComentarioVista comentar(@PathVariable Long id, @Valid @RequestBody Peticiones.NuevoComentario p, UsuarioActual yo) {
        var comentario = publicaciones.comentar(yo, id, p.contenido());
        return vista(comentario, cargos(comentario.getPublicacion(), List.of(comentario)));
    }

    private Map<Long, Relacion> cargos(Publicacion p, List<Comentario> lista) {
        if (!(p instanceof Evento e) || lista.isEmpty()) return Map.of();
        return clubes.cargos(e.getClub().getId(), lista.stream().map(c -> c.getAutor().getId()).distinct().toList());
    }

    private static ComentarioVista vista(Comentario c, Map<Long, Relacion> cargos) {
        return new ComentarioVista(c.getId(), c.getContenido(), c.getCreadoEn(),
                UsuarioResumen.de(c.getAutor()), cargos.get(c.getAutor().getId()));
    }
}
