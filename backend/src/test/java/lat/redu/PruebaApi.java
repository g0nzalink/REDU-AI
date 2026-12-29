package lat.redu;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import com.jayway.jsonpath.JsonPath;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Prueba la API completa, con seguridad y PostgreSQL reales. Cada test crea sus propias personas y clubes. */
@SpringBootTest(properties = {
        "redu.seguridad.jwt-secreto=secreto-de-pruebas-con-mas-de-32-caracteres",
        "redu.admin.email=admin@utec.edu.pe", "redu.admin.contrasena=Admin123!"})
@AutoConfigureMockMvc
@Import(PruebaApi.BaseDatos.class)
abstract class PruebaApi {
    static final String CLAVE = "Segura123!";
    static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0, 0};
    private static final AtomicInteger SECUENCIA = new AtomicInteger();

    @Autowired
    MockMvc mvc;

    @TestConfiguration(proxyBeanMethods = false)
    static class BaseDatos {
        @Bean
        @ServiceConnection
        PostgreSQLContainer postgres() {
            return new PostgreSQLContainer("postgres:17-alpine");
        }
    }

    record Persona(long id, String token, String username, String email) {}

    static int siguiente() {
        return SECUENCIA.incrementAndGet();
    }

    Persona alumno() throws Exception {
        String email = "alumno.n" + siguiente() + "@utec.edu.pe";
        return sesion(pedir(null, "POST", "/auth/registro/alumno", """
                {"email":"%s","username":"alumno%d","contrasena":"%s","carrera":"BIOINGENIERIA"}""".formatted(email, siguiente(), CLAVE)));
    }

    Persona admin() throws Exception {
        return sesion(pedir(null, "POST", "/auth/sesion", """
                {"email":"admin@utec.edu.pe","contrasena":"Admin123!"}"""));
    }

    private Persona sesion(ResultActions r) throws Exception {
        String json = cuerpo(r);
        return new Persona(((Number) JsonPath.read(json, "$.usuario.id")).longValue(), JsonPath.read(json, "$.token"),
                JsonPath.read(json, "$.usuario.username"), JsonPath.read(json, "$.usuario.email"));
    }

    long club() throws Exception {
        int n = siguiente();
        return id(pedir(admin(), "POST", "/admin/clubes",
                "{\"email\":\"club%d@utec.edu.pe\",\"nombre\":\"Club %d\",\"descripcion\":\"Prueba\"}".formatted(n, n)));
    }

    Persona directiva(long club) throws Exception {
        var p = alumno();
        pedir(admin(), "PUT", "/clubes/%d/directiva/%d".formatted(club, p.id()), null);
        return p;
    }

    static String datosEvento(Long club, String titulo, String fecha) {
        return "{\"clubId\":%s,\"titulo\":\"%s\",\"descripcion\":\"Detalle\",\"etiquetas\":[\"TALLER\"],\"fecha\":\"%s\",\"lugar\":\"Patio\"}"
                .formatted(club, titulo, fecha);
    }

    static String datosProyecto(String titulo, String extra) {
        return "{\"titulo\":\"%s\",\"descripcion\":\"Detalle\",\"etiquetas\":[\"IA\"],\"capacidad\":3%s}".formatted(titulo, extra);
    }

    long evento(Persona quien, long club, String titulo) throws Exception {
        return id(enviar(quien, "POST", "/eventos", datosEvento(club, titulo, "2099-05-10T18:00:00"), null));
    }

    /** Un proyecto ya aprobado, que es como lo encuentra el resto de la gente. */
    long proyecto(Persona autor, String titulo, String extra) throws Exception {
        long id = id(enviar(autor, "POST", "/proyectos", datosProyecto(titulo, extra), null));
        cuerpo(pedir(admin(), "PUT", "/admin/proyectos/" + id + "/revision", "{\"aprobado\":true}"));
        return id;
    }

    ResultActions pedir(Persona quien, String metodo, String ruta, String json) throws Exception {
        var r = request(HttpMethod.valueOf(metodo), java.net.URI.create("/api/v1" + ruta));
        if (quien != null) r.header("Authorization", "Bearer " + quien.token());
        if (json != null) r.contentType(MediaType.APPLICATION_JSON).content(json);
        return mvc.perform(r);
    }

    ResultActions enviar(Persona quien, String metodo, String ruta, String datos, byte[] imagen) throws Exception {
        var r = MockMvcRequestBuilders.multipart(HttpMethod.valueOf(metodo), "/api/v1" + ruta);
        if (datos != null) r.file(new MockMultipartFile("datos", "", "application/json", datos.getBytes("UTF-8")));
        if (imagen != null) r.file(new MockMultipartFile("imagen", "foto.png", "image/png", imagen));
        r.header("Authorization", "Bearer " + quien.token());
        return mvc.perform(r);
    }

    static String cuerpo(ResultActions r) throws Exception {
        var respuesta = r.andReturn().getResponse();
        if (respuesta.getStatus() >= 400) throw new AssertionError(respuesta.getStatus() + " " + respuesta.getContentAsString());
        return respuesta.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
    }

    static long id(ResultActions r) throws Exception {
        return ((Number) JsonPath.read(cuerpo(r), "$.id")).longValue();
    }
}
