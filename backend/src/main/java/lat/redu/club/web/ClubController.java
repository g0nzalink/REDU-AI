package lat.redu.club.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import lat.redu.club.Clubes;
import lat.redu.club.Relacion;
import lat.redu.compartido.web.UsuarioActual;
import lat.redu.imagenes.Imagen;
import lat.redu.usuario.UsuarioResumen;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
class ClubController {
    private final Clubes clubes;
    private final ConsultaClubes consulta;

    record NuevoClub(
            @NotBlank(message = "Escribe el correo del club.") @Email(message = "El correo no es válido.") @Size(max = 160) String email,
            @NotBlank(message = "Escribe el nombre del club.") @Size(max = 80, message = "Usa 80 caracteres como máximo.") String nombre,
            @Size(max = 1000, message = "Usa 1000 caracteres como máximo.") String descripcion) {}

    @GetMapping("/clubes")
    List<ClubVista> buscar(@RequestParam(required = false) String q, UsuarioActual yo) {
        return consulta.buscar(q, yo);
    }

    @GetMapping("/clubes/{id}")
    ClubVista ver(@PathVariable Long id, UsuarioActual yo) {
        return consulta.ver(id, yo);
    }

    @GetMapping("/usuarios/{id}/clubes")
    List<ClubVista> deUsuario(@PathVariable Long id) {
        return consulta.deUsuario(id);
    }

    @PostMapping("/admin/clubes")
    @ResponseStatus(HttpStatus.CREATED)
    ClubVista crear(@Valid @RequestBody NuevoClub p, UsuarioActual yo) {
        return consulta.ver(clubes.crear(p.email(), p.nombre(), p.descripcion()).getId(), yo);
    }

    @DeleteMapping("/admin/clubes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void eliminar(@PathVariable Long id) {
        clubes.eliminar(id);
    }

    @PutMapping(path = "/clubes/{id}/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ClubVista cambiarLogo(@PathVariable Long id, @RequestParam MultipartFile imagen, UsuarioActual yo) {
        clubes.cambiarLogo(id, yo, Imagen.de(imagen));
        return consulta.ver(id, yo);
    }

    @GetMapping("/clubes/{id}/seguidores")
    List<UsuarioResumen> seguidores(@PathVariable Long id) {
        return personas(id, Relacion.SEGUIDOR);
    }

    @PutMapping("/clubes/{id}/seguidores/yo")
    ClubVista seguir(@PathVariable Long id, UsuarioActual yo) {
        clubes.seguir(id, yo.id());
        return consulta.ver(id, yo);
    }

    @DeleteMapping("/clubes/{id}/seguidores/yo")
    ClubVista dejarDeSeguir(@PathVariable Long id, UsuarioActual yo) {
        clubes.dejarDeSeguir(id, yo.id());
        return consulta.ver(id, yo);
    }

    @GetMapping("/clubes/{id}/miembros")
    List<UsuarioResumen> miembros(@PathVariable Long id) {
        return personas(id, Relacion.MIEMBRO);
    }

    @PutMapping("/clubes/{id}/miembros/{usuarioId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void agregarMiembro(@PathVariable Long id, @PathVariable Long usuarioId, UsuarioActual yo) {
        clubes.agregarMiembro(id, usuarioId, yo);
    }

    @DeleteMapping("/clubes/{id}/miembros/{usuarioId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void quitarMiembro(@PathVariable Long id, @PathVariable Long usuarioId, UsuarioActual yo) {
        clubes.quitar(id, usuarioId, Relacion.MIEMBRO, yo);
    }

    @GetMapping("/clubes/{id}/directiva")
    List<UsuarioResumen> directiva(@PathVariable Long id) {
        return personas(id, Relacion.DIRECTIVA);
    }

    @PutMapping("/clubes/{id}/directiva/{usuarioId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void designarDirectiva(@PathVariable Long id, @PathVariable Long usuarioId, UsuarioActual yo) {
        clubes.designarDirectiva(id, usuarioId, yo);
    }

    @DeleteMapping("/clubes/{id}/directiva/{usuarioId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void quitarDirectiva(@PathVariable Long id, @PathVariable Long usuarioId, UsuarioActual yo) {
        clubes.quitar(id, usuarioId, Relacion.DIRECTIVA, yo);
    }

    private List<UsuarioResumen> personas(Long id, Relacion relacion) {
        return clubes.personas(id, relacion).stream().map(UsuarioResumen::de).toList();
    }
}
