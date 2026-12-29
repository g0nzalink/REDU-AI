package lat.redu.publicacion.web;

import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import lat.redu.compartido.errores.ReduException;
import lat.redu.compartido.web.UsuarioActual;
import lat.redu.imagenes.Imagen;
import lat.redu.publicacion.internal.Publicaciones;
import lat.redu.publicacion.internal.Reacciones;
import lat.redu.usuario.UsuarioResumen;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
class EventoController {
    private final Publicaciones publicaciones;
    private final ConsultaPublicaciones consulta;
    private final Reacciones reacciones;

    @GetMapping("/eventos/proximos")
    List<PublicacionVista> proximos(@RequestParam(defaultValue = "5") int limite, UsuarioActual yo) {
        return consulta.proximos(limite, yo);
    }

    /** Calendario personal: solo los eventos a los que asisto, ambos días incluidos. */
    @GetMapping("/yo/agenda")
    List<PublicacionVista> agenda(@RequestParam LocalDate desde, @RequestParam LocalDate hasta, UsuarioActual yo) {
        return consulta.agenda(desde, hasta, yo);
    }

    @PostMapping(path = "/eventos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    PublicacionVista crear(@Valid @RequestPart("datos") Peticiones.DatosEvento p,
                           @RequestPart(required = false) MultipartFile imagen, UsuarioActual yo) {
        if (p.clubId() == null) throw ReduException.invalido("Elige el club que organiza.");
        var evento = publicaciones.crearEvento(yo, p.clubId(), p.titulo(), p.descripcion(), p.etiquetas(),
                p.fecha(), p.lugar(), imagen == null ? null : Imagen.de(imagen));
        return consulta.ver(evento.getId(), yo);
    }

    @PutMapping(path = "/eventos/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    PublicacionVista editar(@PathVariable Long id, @Valid @RequestPart("datos") Peticiones.DatosEvento p,
                            @RequestPart(required = false) MultipartFile imagen, UsuarioActual yo) {
        publicaciones.editarEvento(yo, id, p.titulo(), p.descripcion(), p.etiquetas(), p.fecha(), p.lugar(),
                imagen == null ? null : Imagen.de(imagen));
        return consulta.ver(id, yo);
    }

    @GetMapping("/eventos/{id}/asistentes")
    List<UsuarioResumen> asistentes(@PathVariable Long id, UsuarioActual yo) {
        publicaciones.obtener(id, yo);
        return reacciones.asistentes(id).stream().map(UsuarioResumen::de).toList();
    }

    @PutMapping("/eventos/{id}/asistentes/yo")
    PublicacionVista asistir(@PathVariable Long id, UsuarioActual yo) {
        publicaciones.asistencia(yo, id, true);
        return consulta.ver(id, yo);
    }

    @DeleteMapping("/eventos/{id}/asistentes/yo")
    PublicacionVista noAsistir(@PathVariable Long id, UsuarioActual yo) {
        publicaciones.asistencia(yo, id, false);
        return consulta.ver(id, yo);
    }
}
