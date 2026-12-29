package lat.redu.publicacion.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lat.redu.compartido.web.UsuarioActual;
import lat.redu.publicacion.internal.Publicaciones;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Revisión administrativa de proyectos. La cola está en {@code GET /publicaciones?revision=PENDIENTE}. */
@RestController
@RequestMapping("/api/v1/admin/proyectos")
@RequiredArgsConstructor
class RevisionController {
    private final Publicaciones publicaciones;
    private final ConsultaPublicaciones consulta;

    record Decision(
            @NotNull(message = "Indica si apruebas el proyecto.") Boolean aprobado,
            @Size(max = 200, message = "Usa 200 caracteres como máximo.") String motivo) {}

    @PutMapping("/{id}/revision")
    PublicacionVista revisar(@PathVariable Long id, @Valid @RequestBody Decision d, UsuarioActual yo) {
        publicaciones.revisar(yo, id, d.aprobado(), d.motivo());
        return consulta.ver(id, yo);
    }
}
