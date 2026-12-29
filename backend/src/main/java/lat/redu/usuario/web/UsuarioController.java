package lat.redu.usuario.web;

import jakarta.validation.Valid;
import lat.redu.compartido.errores.ReduException;
import lat.redu.compartido.web.Pagina;
import lat.redu.compartido.web.UsuarioActual;
import lat.redu.imagenes.Imagen;
import lat.redu.usuario.Usuario;
import lat.redu.usuario.Usuarios;
import lat.redu.usuario.internal.Cuentas;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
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
class UsuarioController {
    private final Usuarios usuarios;
    private final Cuentas cuentas;

    @GetMapping("/yo")
    PerfilVista yo(UsuarioActual yo) {
        return PerfilVista.de(usuarios.obtener(yo.id()));
    }

    @PatchMapping("/yo")
    PerfilVista editar(UsuarioActual yo, @Valid @RequestBody Peticiones.EdicionPerfil p) {
        return PerfilVista.de(usuarios.editarPerfil(yo.id(), p.username(), p.descripcion()));
    }

    @PutMapping(path = "/yo/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    PerfilVista cambiarFoto(UsuarioActual yo, @RequestParam MultipartFile imagen) {
        return PerfilVista.de(usuarios.cambiarFoto(yo.id(), Imagen.de(imagen)));
    }

    @GetMapping("/usuarios")
    Pagina<PerfilVista> buscar(@RequestParam(required = false) String q,
                               @RequestParam(defaultValue = "0") int pagina,
                               @RequestParam(defaultValue = "20") int tamano) {
        return Pagina.de(usuarios.buscar(q, Pagina.pedir(pagina, tamano, Sort.by("username"))), PerfilVista::de);
    }

    @GetMapping("/usuarios/{id}")
    PerfilVista ver(@PathVariable Long id) {
        return PerfilVista.de(usuarios.obtener(id));
    }

    @PostMapping("/admin/usuarios")
    @ResponseStatus(HttpStatus.CREATED)
    PerfilVista crear(@Valid @RequestBody Peticiones.NuevoUsuario p) {
        Usuario creado = switch (p.rol()) {
            case ALUMNO -> {
                if (p.carrera() == null) throw ReduException.invalido("Elige la carrera del alumno.");
                yield cuentas.registrarAlumno(p.email(), p.username(), p.contrasena(), p.carrera());
            }
            case PROFESOR -> {
                if (p.departamento() == null) throw ReduException.invalido("Elige el departamento del profesor.");
                yield cuentas.registrarProfesor(p.email(), p.username(), p.contrasena(), p.departamento());
            }
            case ADMINISTRADOR -> cuentas.registrarAdministrador(p.email(), p.username(), p.contrasena());
        };
        return PerfilVista.de(creado);
    }
}
