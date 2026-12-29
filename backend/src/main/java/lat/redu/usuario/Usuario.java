package lat.redu.usuario;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Locale;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "usuarios")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Usuario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String email;
    private String username;
    private String contrasenaHash;
    private String descripcion;
    private String fotoUrl;
    @Enumerated(EnumType.STRING)
    private Rol rol;
    @Enumerated(EnumType.STRING)
    private Carrera carrera;
    @Enumerated(EnumType.STRING)
    private Departamento departamento;
    private Instant creadoEn;

    private Usuario(Rol rol, String email, String username, String contrasenaHash) {
        this.rol = rol;
        this.email = normalizarEmail(email);
        this.username = username.strip();
        this.contrasenaHash = contrasenaHash;
        this.creadoEn = Instant.now();
    }

    public static Usuario alumno(String email, String username, String contrasenaHash, Carrera carrera) {
        var usuario = new Usuario(Rol.ALUMNO, email, username, contrasenaHash);
        usuario.carrera = carrera;
        return usuario;
    }

    public static Usuario profesor(String email, String username, String contrasenaHash, Departamento departamento) {
        var usuario = new Usuario(Rol.PROFESOR, email, username, contrasenaHash);
        usuario.departamento = departamento;
        return usuario;
    }

    public static Usuario administrador(String email, String username, String contrasenaHash) {
        return new Usuario(Rol.ADMINISTRADOR, email, username, contrasenaHash);
    }

    public static String normalizarEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    public void editarPerfil(String username, String descripcion) {
        this.username = username.strip();
        this.descripcion = descripcion == null || descripcion.isBlank() ? null : descripcion.strip();
    }

    public void cambiarFoto(String url) {
        this.fotoUrl = url;
    }
}
