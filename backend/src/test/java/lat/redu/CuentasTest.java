package lat.redu;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CuentasTest extends PruebaApi {

    @ParameterizedTest
    @CsvSource({
            "alumno,   juan.perez@gmail.com,  Segura123!, institucional",
            "alumno,   juanperez@utec.edu.pe, Segura123!, punto",
            "profesor, juan.perez@utec.edu.pe, Segura123!, punto",
            "alumno,   no-es-correo,          Segura123!, campos",
            "alumno,   juan.perez@utec.edu.pe, sencilla,  campos"})
    void rechazaRegistrosInvalidos(String tipo, String email, String clave, String mensaje) throws Exception {
        pedir(null, "POST", "/auth/registro/" + tipo, """
                {"email":"%s","username":"juan","contrasena":"%s","carrera":"BIOINGENIERIA","departamento":"CIENCIAS"}""".formatted(email, clave))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString(mensaje)));
    }

    @Test
    void registraProfesorSinDistinguirMayusculasEnElCorreo() throws Exception {
        pedir(null, "POST", "/auth/registro/profesor", """
                {"email":"LGarcia@utec.edu.pe","username":"lgarcia","contrasena":"Segura123!","departamento":"CIENCIAS"}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuario.rol").value("PROFESOR"))
                .andExpect(jsonPath("$.usuario.email").value("lgarcia@utec.edu.pe"));
        pedir(null, "POST", "/auth/sesion", "{\"email\":\"lgarcia@UTEC.edu.pe\",\"contrasena\":\"Segura123!\"}")
                .andExpect(status().isOk());
    }

    @Test
    void correoYNombreSonUnicos() throws Exception {
        var p = alumno();
        String base = "{\"email\":\"%s\",\"username\":\"%s\",\"contrasena\":\"Segura123!\",\"carrera\":\"BIOINGENIERIA\"}";
        pedir(null, "POST", "/auth/registro/alumno", base.formatted(p.email(), "otro-nombre")).andExpect(status().isConflict());
        pedir(null, "POST", "/auth/registro/alumno", base.formatted("otro.correo@utec.edu.pe", p.username().toUpperCase()))
                .andExpect(status().isConflict());
    }

    @Test
    void credencialesIncorrectasDanElMismoError() throws Exception {
        var p = alumno();
        for (String email : new String[]{p.email(), "nadie.aqui@utec.edu.pe"}) {
            pedir(null, "POST", "/auth/sesion", "{\"email\":\"%s\",\"contrasena\":\"incorrecta\"}".formatted(email))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.detail").value("El correo o la contraseña no son correctos."));
        }
    }

    @Test
    void sinSesionNoSeVeNada() throws Exception {
        for (String ruta : new String[]{"/yo", "/usuarios", "/clubes", "/publicaciones", "/tiempo-real"}) {
            pedir(null, "GET", ruta, null).andExpect(status().isUnauthorized());
        }
        pedir(new Persona(1, "token-falso", "", ""), "GET", "/yo", null).andExpect(status().isUnauthorized());
    }

    @Test
    void editaSoloSuPerfil() throws Exception {
        var p = alumno();
        var otro = alumno();
        pedir(p, "PATCH", "/yo", "{\"username\":\"%s\",\"descripcion\":\"Hola\"}".formatted(p.username()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.descripcion").value("Hola"));
        pedir(p, "PATCH", "/yo", "{\"username\":\"%s\"}".formatted(otro.username())).andExpect(status().isConflict());
        pedir(p, "GET", "/usuarios/" + otro.id(), null).andExpect(jsonPath("$.descripcion").doesNotExist());
    }

    @Test
    void subeFotoYLaReemplaza() throws Exception {
        var p = alumno();
        String primera = JsonPath.read(cuerpo(enviar(p, "PUT", "/yo/foto", null, PNG)), "$.fotoUrl");
        pedir(null, "GET", primera.substring("/api/v1".length()), null)
                .andExpect(status().isOk()).andExpect(header().string("Content-Type", "image/png"));
        cuerpo(enviar(p, "PUT", "/yo/foto", null, PNG));
        pedir(null, "GET", primera.substring("/api/v1".length()), null).andExpect(status().isNotFound());
    }

    @Test
    void rechazaArchivosQueNoSonImagenes() throws Exception {
        enviar(alumno(), "PUT", "/yo/foto", null, "<script>alert(1)</script>".getBytes()).andExpect(status().isBadRequest());
    }

    @Test
    void elDirectorioOcultaAdministradores() throws Exception {
        pedir(alumno(), "GET", "/usuarios?q=admin", null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.contenido", empty()));
    }

    @Test
    void soloElAdministradorCreaCuentas() throws Exception {
        String json = "{\"email\":\"jefe@utec.edu.pe\",\"username\":\"jefe\",\"contrasena\":\"Segura123!\",\"rol\":\"ADMINISTRADOR\"}";
        pedir(alumno(), "POST", "/admin/usuarios", json).andExpect(status().isForbidden());
        pedir(admin(), "POST", "/admin/usuarios", json).andExpect(status().isCreated());
    }
}
