package lat.redu.publicacion.web;

import jakarta.validation.Valid;
import lat.redu.compartido.web.UsuarioActual;
import lat.redu.imagenes.Imagen;
import lat.redu.publicacion.internal.EstadoProyecto;
import lat.redu.publicacion.internal.Publicaciones;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/proyectos")
@RequiredArgsConstructor
class ProyectoController {
    private final Publicaciones publicaciones;
    private final ConsultaPublicaciones consulta;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    PublicacionVista crear(@Valid @RequestPart("datos") Peticiones.DatosProyecto p,
                           @RequestPart(required = false) MultipartFile imagen, UsuarioActual yo) {
        var proyecto = publicaciones.crearProyecto(yo, p.titulo(), p.descripcion(), p.etiquetas(), p.capacidad(),
                p.cierre(), imagen == null ? null : Imagen.de(imagen));
        return consulta.ver(proyecto.getId(), yo);
    }

    @PutMapping(path = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    PublicacionVista editar(@PathVariable Long id, @Valid @RequestPart("datos") Peticiones.DatosProyecto p,
                            @RequestPart(required = false) MultipartFile imagen, UsuarioActual yo) {
        publicaciones.editarProyecto(yo, id, p.titulo(), p.descripcion(), p.etiquetas(), p.capacidad(),
                p.estado() == null ? EstadoProyecto.ACTIVO : p.estado(), p.cierre(),
                imagen == null ? null : Imagen.de(imagen));
        return consulta.ver(id, yo);
    }
}
