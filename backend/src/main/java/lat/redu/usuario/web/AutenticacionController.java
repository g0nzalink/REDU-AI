package lat.redu.usuario.web;

import jakarta.validation.Valid;
import java.time.Instant;
import lat.redu.usuario.internal.Cuentas;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
class AutenticacionController {
    private final Cuentas cuentas;

    record SesionVista(String token, Instant expiraEn, PerfilVista usuario) {
        static SesionVista de(Cuentas.Sesion s) {
            return new SesionVista(s.token(), s.expiraEn(), PerfilVista.de(s.usuario()));
        }
    }

    @PostMapping("/sesion")
    SesionVista iniciarSesion(@Valid @RequestBody Peticiones.InicioSesion p) {
        return SesionVista.de(cuentas.iniciarSesion(p.email(), p.contrasena()));
    }

    @PostMapping("/registro/alumno")
    @ResponseStatus(HttpStatus.CREATED)
    SesionVista registrarAlumno(@Valid @RequestBody Peticiones.RegistroAlumno p) {
        return SesionVista.de(cuentas.abrirSesion(
                cuentas.registrarAlumno(p.email(), p.username(), p.contrasena(), p.carrera())));
    }

    @PostMapping("/registro/profesor")
    @ResponseStatus(HttpStatus.CREATED)
    SesionVista registrarProfesor(@Valid @RequestBody Peticiones.RegistroProfesor p) {
        return SesionVista.de(cuentas.abrirSesion(
                cuentas.registrarProfesor(p.email(), p.username(), p.contrasena(), p.departamento())));
    }
}
