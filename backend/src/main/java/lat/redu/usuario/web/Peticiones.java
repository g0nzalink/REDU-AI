package lat.redu.usuario.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lat.redu.usuario.Carrera;
import lat.redu.usuario.Departamento;
import lat.redu.usuario.Rol;

final class Peticiones {
    private Peticiones() {}

    // bcrypt solo usa los primeros 72 bytes, de ahí el máximo.
    private static final String CONTRASENA = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,72}$";
    private static final String AYUDA_CONTRASENA = "Usa 8 caracteres o más, con mayúscula, minúscula, número y símbolo.";

    record InicioSesion(@NotBlank(message = "Escribe tu correo.") String email,
                        @NotBlank(message = "Escribe tu contraseña.") String contrasena) {}

    record RegistroAlumno(
            @NotBlank(message = "Escribe tu correo.") @Email(message = "El correo no es válido.") @Size(max = 160) String email,
            @NotBlank(message = "Elige un nombre de usuario.") @Size(min = 3, max = 40, message = "Usa entre 3 y 40 caracteres.") String username,
            @NotNull(message = AYUDA_CONTRASENA) @Pattern(regexp = CONTRASENA, message = AYUDA_CONTRASENA) String contrasena,
            @NotNull(message = "Elige tu carrera.") Carrera carrera) {}

    record RegistroProfesor(
            @NotBlank(message = "Escribe tu correo.") @Email(message = "El correo no es válido.") @Size(max = 160) String email,
            @NotBlank(message = "Elige un nombre de usuario.") @Size(min = 3, max = 40, message = "Usa entre 3 y 40 caracteres.") String username,
            @NotNull(message = AYUDA_CONTRASENA) @Pattern(regexp = CONTRASENA, message = AYUDA_CONTRASENA) String contrasena,
            @NotNull(message = "Elige tu departamento.") Departamento departamento) {}

    record NuevoUsuario(
            @NotBlank(message = "Escribe el correo.") @Email(message = "El correo no es válido.") @Size(max = 160) String email,
            @NotBlank(message = "Elige un nombre de usuario.") @Size(min = 3, max = 40, message = "Usa entre 3 y 40 caracteres.") String username,
            @NotNull(message = AYUDA_CONTRASENA) @Pattern(regexp = CONTRASENA, message = AYUDA_CONTRASENA) String contrasena,
            @NotNull(message = "Elige un rol.") Rol rol,
            Carrera carrera,
            Departamento departamento) {}

    record EdicionPerfil(
            @NotBlank(message = "Elige un nombre de usuario.") @Size(min = 3, max = 40, message = "Usa entre 3 y 40 caracteres.") String username,
            @Size(max = 500, message = "Usa 500 caracteres como máximo.") String descripcion) {}
}
