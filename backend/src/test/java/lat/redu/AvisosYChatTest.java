package lat.redu;

import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

class AvisosYChatTest extends PruebaApi {

    private void esperarAviso(Persona p, String texto) {
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> pedir(p, "GET", "/notificaciones", null)
                .andExpect(jsonPath("$.contenido[0].mensaje", containsString(texto))));
    }

    @Test
    void cadaAccionAvisaAQuienCorresponde() throws Exception {
        long club = club();
        var directiva = directiva(club);
        var seguidor = alumno();
        pedir(seguidor, "PUT", "/clubes/" + club + "/seguidores/yo", null);

        long id = evento(directiva, club, "Feria");
        esperarAviso(seguidor, "publicó un evento: «Feria»");
        pedir(seguidor, "PUT", "/eventos/" + id + "/asistentes/yo", null);
        esperarAviso(directiva, "asistirá a «Feria»");
        pedir(seguidor, "PUT", "/publicaciones/" + id + "/me-gusta", null);
        esperarAviso(directiva, "le gustó «Feria»");
        pedir(seguidor, "POST", "/publicaciones/" + id + "/comentarios", "{\"contenido\":\"Voy\"}");
        esperarAviso(directiva, "comentó en «Feria»");
        cuerpo(enviar(directiva, "PUT", "/eventos/" + id, datosEvento(club, "Gran feria", "2099-05-11T18:00:00"), null));
        esperarAviso(seguidor, "Cambió un evento al que asistes: «Gran feria»");
        pedir(directiva, "DELETE", "/publicaciones/" + id, null).andExpect(status().isNoContent());
        esperarAviso(seguidor, "Se canceló «Gran feria»");
    }

    @Test
    void laRevisionDeProyectosAvisaAAmbasPartes() throws Exception {
        var autor = alumno();
        long id = id(enviar(autor, "POST", "/proyectos", datosProyecto("Telescopio", ""), null));
        esperarAviso(admin(), "envió un proyecto a revisión: «Telescopio»");
        pedir(admin(), "PUT", "/admin/proyectos/" + id + "/revision", "{\"aprobado\":false,\"motivo\":\"Agrega fechas\"}");
        esperarAviso(autor, "«Telescopio» necesita cambios: Agrega fechas");
    }

    @Test
    void nadieMarcaAvisosAjenos() throws Exception {
        long club = club();
        var autor = directiva(club);
        var otro = alumno();
        long id = evento(autor, club, "Avisos");
        pedir(autor, "PUT", "/publicaciones/" + id + "/me-gusta", null);
        pedir(otro, "PUT", "/publicaciones/" + id + "/me-gusta", null);
        esperarAviso(autor, otro.username());
        String json = cuerpo(pedir(autor, "GET", "/notificaciones", null));
        org.assertj.core.api.Assertions.assertThat(JsonPath.<List<?>>read(json, "$.contenido")).hasSize(1);
        int aviso = JsonPath.read(json, "$.contenido[0].id");

        pedir(otro, "PUT", "/notificaciones/" + aviso + "/leida", null).andExpect(status().isNotFound());
        pedir(autor, "GET", "/notificaciones/sin-leer", null).andExpect(jsonPath("$.total").value(1));
        pedir(autor, "PUT", "/notificaciones/" + aviso + "/leida", null).andExpect(status().isNoContent());
        pedir(autor, "GET", "/notificaciones?soloSinLeer=true", null).andExpect(jsonPath("$.contenido", empty()));
    }

    @Test
    void chatDirectoEsUnicoPrivadoYCuentaLoNoLeido() throws Exception {
        var a = alumno();
        var b = alumno();
        long chat = id(pedir(a, "POST", "/chats", "{\"usuarioId\":" + b.id() + "}"));
        org.assertj.core.api.Assertions.assertThat(id(pedir(b, "POST", "/chats", "{\"usuarioId\":" + a.id() + "}"))).isEqualTo(chat);
        pedir(a, "POST", "/chats", "{\"usuarioId\":" + a.id() + "}").andExpect(status().isBadRequest());

        String mensajes = "/chats/" + chat + "/mensajes";
        pedir(a, "POST", mensajes, "{\"contenido\":\"hola\"}").andExpect(status().isCreated());
        pedir(a, "POST", mensajes, "{\"contenido\":\"¿estás?\"}");
        pedir(b, "GET", "/chats", null).andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].sinLeer").value(2))
                .andExpect(jsonPath("$[0].con.username").value(a.username()))
                .andExpect(jsonPath("$[0].ultimoMensaje.contenido").value("¿estás?"));
        pedir(a, "GET", "/chats", null).andExpect(jsonPath("$[0].sinLeer").value(0));
        pedir(b, "PUT", "/chats/" + chat + "/leido", null).andExpect(status().isNoContent());
        pedir(b, "GET", "/chats", null).andExpect(jsonPath("$[0].sinLeer").value(0));

        var intruso = alumno();
        pedir(intruso, "GET", mensajes, null).andExpect(status().isNotFound());
        pedir(intruso, "POST", mensajes, "{\"contenido\":\"hey\"}").andExpect(status().isNotFound());
    }

    @Test
    void losMensajesLleganEnVivo() throws Exception {
        var a = alumno();
        var b = alumno();
        long chat = id(pedir(a, "POST", "/chats", "{\"usuarioId\":" + b.id() + "}"));
        var conexion = mvc.perform(get("/api/v1/tiempo-real").header("Authorization", "Bearer " + b.token())).andReturn();
        pedir(a, "POST", "/chats/" + chat + "/mensajes", "{\"contenido\":\"hola\"}").andExpect(status().isCreated());
        await().atMost(Duration.ofSeconds(5)).until(() ->
                conexion.getResponse().getContentAsString().contains("event:mensaje"));
    }
}
