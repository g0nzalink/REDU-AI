package lat.redu.usuario.internal;

import java.time.Duration;
import java.time.Instant;
import lat.redu.compartido.config.PropiedadesSeguridad;
import lat.redu.compartido.errores.ReduException;
import lat.redu.usuario.Carrera;
import lat.redu.usuario.Departamento;
import lat.redu.usuario.Rol;
import lat.redu.usuario.Usuario;
import lat.redu.usuario.UsuarioRegistrado;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registro e inicio de sesión. */
@Service
public class Cuentas {
    private final UsuarioRepository repositorio;
    private final PasswordEncoder codificador;
    private final JwtEncoder jwt;
    private final Duration duracion;
    private final PropiedadesRegistro registro;
    private final ApplicationEventPublisher eventos;
    private final String hashSenuelo;

    Cuentas(UsuarioRepository repositorio, PasswordEncoder codificador, JwtEncoder jwt,
            PropiedadesSeguridad seguridad, PropiedadesRegistro registro, ApplicationEventPublisher eventos) {
        this.repositorio = repositorio;
        this.codificador = codificador;
        this.jwt = jwt;
        this.duracion = seguridad.jwtDuracion();
        this.registro = registro;
        this.eventos = eventos;
        this.hashSenuelo = codificador.encode("no-corresponde-a-nadie");
    }

    public record Sesion(String token, Instant expiraEn, Usuario usuario) {}

    @Transactional
    public Usuario registrarAlumno(String email, String username, String contrasena, Carrera carrera) {
        validarCorreo(email, Rol.ALUMNO);
        return guardar(Usuario.alumno(email, username, codificador.encode(contrasena), carrera));
    }

    @Transactional
    public Usuario registrarProfesor(String email, String username, String contrasena, Departamento departamento) {
        validarCorreo(email, Rol.PROFESOR);
        return guardar(Usuario.profesor(email, username, codificador.encode(contrasena), departamento));
    }

    @Transactional
    public Usuario registrarAdministrador(String email, String username, String contrasena) {
        return guardar(Usuario.administrador(email, username, codificador.encode(contrasena)));
    }

    @Transactional(readOnly = true)
    public Sesion iniciarSesion(String email, String contrasena) {
        var usuario = repositorio.findByEmail(Usuario.normalizarEmail(email));
        // Se compara siempre, para que el tiempo de respuesta no revele si el correo existe.
        boolean valida = codificador.matches(contrasena, usuario.map(Usuario::getContrasenaHash).orElse(hashSenuelo));
        if (usuario.isEmpty() || !valida) {
            throw ReduException.noAutenticado("El correo o la contraseña no son correctos.");
        }
        return abrirSesion(usuario.get());
    }

    public Sesion abrirSesion(Usuario usuario) {
        var ahora = Instant.now();
        var expira = ahora.plus(duracion);
        var claims = JwtClaimsSet.builder()
                .subject(usuario.getId().toString())
                .claim("rol", usuario.getRol().name())
                .issuedAt(ahora)
                .expiresAt(expira)
                .build();
        var cabecera = JwsHeader.with(MacAlgorithm.HS256).build();
        return new Sesion(jwt.encode(JwtEncoderParameters.from(cabecera, claims)).getTokenValue(), expira, usuario);
    }

    private Usuario guardar(Usuario usuario) {
        if (repositorio.existsByEmail(usuario.getEmail())) {
            throw ReduException.conflicto("Ese correo ya está registrado.");
        }
        if (repositorio.existsByUsernameIgnoreCase(usuario.getUsername())) {
            throw ReduException.conflicto("Ese nombre de usuario ya está en uso.");
        }
        var guardado = repositorio.save(usuario);
        eventos.publishEvent(new UsuarioRegistrado(guardado.getId(), guardado.getEmail(), guardado.getUsername(), guardado.getRol()));
        return guardado;
    }

    private void validarCorreo(String email, Rol rol) {
        if (registro.dominios().isEmpty()) return;
        String normalizado = Usuario.normalizarEmail(email);
        int arroba = normalizado.lastIndexOf('@');
        if (!registro.dominios().contains(normalizado.substring(arroba + 1))) {
            throw ReduException.invalido("Usa tu correo institucional (@" + String.join(", @", registro.dominios()) + ").");
        }
        if (!registro.puntoDistingueAlumnos()) return;
        boolean conPunto = normalizado.substring(0, arroba).contains(".");
        if (rol == Rol.ALUMNO && !conPunto) {
            throw ReduException.invalido("El correo de alumno lleva un punto: nombre.apellido@" + registro.dominios().getFirst());
        }
        if (rol == Rol.PROFESOR && conPunto) {
            throw ReduException.invalido("El correo de profesor no lleva punto antes del @.");
        }
    }
}
