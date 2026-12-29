package lat.redu.usuario.internal;

import lat.redu.usuario.Usuario;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Crea la primera cuenta de administrador si se configuró una contraseña. No hay credenciales por defecto. */
@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
class AdministradorInicial implements ApplicationRunner {
    private final UsuarioRepository repositorio;
    private final Cuentas cuentas;
    @Value("${redu.admin.email:}")
    private String email;
    @Value("${redu.admin.contrasena:}")
    private String contrasena;

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank() || contrasena.isBlank() || repositorio.existsByEmail(Usuario.normalizarEmail(email))) return;
        cuentas.registrarAdministrador(email, "admin", contrasena);
        log.info("Cuenta de administrador creada: {}", email);
    }
}
