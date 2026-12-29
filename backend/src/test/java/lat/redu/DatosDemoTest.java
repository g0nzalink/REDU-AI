package lat.redu;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "redu.demo=true")
class DatosDemoTest extends PruebaApi {
    @Test
    void cargaPublicacionesYUnaCuentaParaProbar() throws Exception {
        String token = JsonPath.read(cuerpo(pedir(null, "POST", "/auth/sesion",
                "{\"email\":\"ana.torres@utec.edu.pe\",\"contrasena\":\"Demo1234!\"}")), "$.token");
        var ana = new Persona(0, token, "", "");
        pedir(ana, "GET", "/publicaciones", null).andExpect(jsonPath("$.contenido", hasSize(7)));
        pedir(ana, "GET", "/eventos/proximos", null).andExpect(jsonPath("$", hasSize(4)));
        pedir(null, "GET", "/auth/demo", null).andExpect(jsonPath("$[0].email").value("ana.torres@utec.edu.pe"));
        pedir(ana, "GET", "/chats", null).andExpect(jsonPath("$[0].sinLeer").value(2));
    }
}
