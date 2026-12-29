package lat.redu.demo;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Solo actúa sobre una base sin publicaciones, así que nunca toca datos reales. */
@Slf4j
@Component
@Order(2)
@ConditionalOnProperty("redu.demo")
@RequiredArgsConstructor
class DatosDemo implements ApplicationRunner {
    static final String CONTRASENA = "Demo1234!";
    private final JdbcTemplate jdbc;
    private final PasswordEncoder codificador;

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        Long existentes = jdbc.queryForObject(
                "select (select count(*) from publicaciones) + (select count(*) from usuarios where rol <> 'ADMINISTRADOR')", Long.class);
        if (existentes == null || existentes > 0) return;
        String sql = new ClassPathResource("demo/datos.sql").getContentAsString(StandardCharsets.UTF_8);
        jdbc.execute(sql.replace("__HASH__", codificador.encode(CONTRASENA)));
        log.info("Datos de demostración cargados. Prueba con ana.torres@utec.edu.pe / {}", CONTRASENA);
    }
}
