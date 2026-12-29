package lat.redu;

import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

class PublicacionesTest extends PruebaApi {

    @Test
    void soloLaDirectivaPublicaEventosDeSuClub() throws Exception {
        long club = club();
        String datos = datosEvento(club, "Charla", "2099-01-01T10:00:00");
        enviar(alumno(), "POST", "/eventos", datos, null).andExpect(status().isForbidden());
        enviar(directiva(club()), "POST", "/eventos", datos, null).andExpect(status().isForbidden());
        enviar(directiva(club), "POST", "/eventos", datos, PNG).andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("EVENTO"))
                .andExpect(jsonPath("$.evento.fecha").value("2099-01-01T10:00:00"))
                .andExpect(jsonPath("$.imagenUrl").isNotEmpty())
                .andExpect(jsonPath("$.puedoEditar").value(true));
        enviar(admin(), "POST", "/eventos", datos, null).andExpect(status().isCreated());
    }

    @Test
    void validaLosDatosDelEvento() throws Exception {
        long club = club();
        enviar(directiva(club), "POST", "/eventos", "{\"clubId\":" + club + ",\"titulo\":\" \",\"etiquetas\":[]}", null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.titulo").exists()).andExpect(jsonPath("$.errores.etiquetas").exists())
                .andExpect(jsonPath("$.errores.fecha").exists()).andExpect(jsonPath("$.errores.lugar").exists());
    }

    @Test
    void elAutorEditaSuProyectoYElAdministradorPuedeBorrarlo() throws Exception {
        var autor = alumno();
        var otro = alumno();
        long id = proyecto(autor, "Dron", "");
        pedir(otro, "DELETE", "/publicaciones/" + id, null).andExpect(status().isForbidden());
        enviar(otro, "PUT", "/proyectos/" + id, datosProyecto("Mío", ""), null).andExpect(status().isForbidden());
        enviar(autor, "PUT", "/proyectos/" + id, datosProyecto("Dron 2", ",\"estado\":\"INACTIVO\""), null)
                .andExpect(jsonPath("$.titulo").value("Dron 2"))
                .andExpect(jsonPath("$.proyecto.estado").value("INACTIVO"))
                .andExpect(jsonPath("$.modificadaEn").isNotEmpty());
        pedir(admin(), "DELETE", "/publicaciones/" + id, null).andExpect(status().isNoContent());
    }

    @Test
    void unProyectoVencidoFiguraCerrado() throws Exception {
        var p = alumno();
        proyecto(p, "Vencido", ",\"cierre\":\"2020-01-01\"");
        proyecto(p, "Vigente", ",\"cierre\":\"2099-01-01\"");
        String base = "/publicaciones?tipo=PROYECTO&autorId=" + p.id();
        pedir(p, "GET", base + "&estado=CERRADO", null)
                .andExpect(jsonPath("$.contenido", hasSize(1))).andExpect(jsonPath("$.contenido[0].titulo").value("Vencido"))
                .andExpect(jsonPath("$.contenido[0].proyecto.estado").value("CERRADO"));
        pedir(p, "GET", base + "&estado=ACTIVO", null)
                .andExpect(jsonPath("$.contenido", hasSize(1))).andExpect(jsonPath("$.contenido[0].titulo").value("Vigente"));
    }

    @Test
    void filtraYPagina() throws Exception {
        long club = club();
        var d = directiva(club);
        evento(d, club, "Concierto de música andina");
        for (int i = 0; i < 3; i++) evento(d, club, "Reunión " + i);
        proyecto(d, "Partitura digital", "");
        String mios = "/publicaciones?autorId=" + d.id();
        pedir(d, "GET", mios + "&tamano=2", null)
                .andExpect(jsonPath("$.contenido", hasSize(2))).andExpect(jsonPath("$.hayMas").value(true))
                .andExpect(jsonPath("$.total").value(5)).andExpect(jsonPath("$.contenido[0].titulo").value("Partitura digital"));
        pedir(d, "GET", mios + "&tamano=2&pagina=2", null)
                .andExpect(jsonPath("$.contenido", hasSize(1))).andExpect(jsonPath("$.hayMas").value(false));
        pedir(d, "GET", mios + "&q=MUSICA", null).andExpect(jsonPath("$.contenido", hasSize(1)));
        pedir(d, "GET", mios + "&etiqueta=IA", null).andExpect(jsonPath("$.contenido", hasSize(1)));
        pedir(d, "GET", "/publicaciones?clubId=" + club, null).andExpect(jsonPath("$.contenido", hasSize(4)));
        pedir(d, "GET", mios + "&cuando=PROXIMOS", null).andExpect(jsonPath("$.contenido", hasSize(4)));
        pedir(d, "GET", mios + "&cuando=PASADOS", null).andExpect(jsonPath("$.contenido", empty()));
        pedir(d, "GET", "/publicaciones?etiqueta=NO_EXISTE", null).andExpect(status().isBadRequest());
    }

    @Test
    void losEventosProximosVanPorFecha() throws Exception {
        long club = club();
        var d = directiva(club);
        id(enviar(d, "POST", "/eventos", datosEvento(club, "Lejano", "2099-12-01T10:00:00"), null));
        id(enviar(d, "POST", "/eventos", datosEvento(club, "Cercano", "2099-01-01T10:00:00"), null));
        id(enviar(d, "POST", "/eventos", datosEvento(club, "Medio", "2099-06-01T10:00:00"), null));
        pedir(d, "GET", "/publicaciones?cuando=PROXIMOS&clubId=" + club, null)
                .andExpect(jsonPath("$.contenido[*].titulo").value(org.hamcrest.Matchers.contains("Cercano", "Medio", "Lejano")));
    }

    @Test
    void meGustaNoSeDuplica() throws Exception {
        var p = alumno();
        long id = proyecto(p, "Likes", "");
        String ruta = "/publicaciones/" + id + "/me-gusta";
        pedir(p, "PUT", ruta, null);
        pedir(p, "PUT", ruta, null).andExpect(jsonPath("$.meGusta").value(1)).andExpect(jsonPath("$.leDiMeGusta").value(true));
        pedir(alumno(), "GET", "/publicaciones/" + id, null)
                .andExpect(jsonPath("$.meGusta").value(1)).andExpect(jsonPath("$.leDiMeGusta").value(false));
        pedir(p, "GET", ruta, null).andExpect(jsonPath("$[0].username").value(p.username()));
        pedir(p, "DELETE", ruta, null).andExpect(jsonPath("$.meGusta").value(0));
    }

    @Test
    void losComentariosMuestranElCargoEnElClub() throws Exception {
        long club = club();
        var d = directiva(club);
        var m = alumno();
        pedir(d, "PUT", "/clubes/%d/miembros/%d".formatted(club, m.id()), null);
        String ruta = "/publicaciones/" + evento(d, club, "Debate") + "/comentarios";
        pedir(alumno(), "POST", ruta, "{\"contenido\":\"uno\"}").andExpect(status().isCreated());
        pedir(m, "POST", ruta, "{\"contenido\":\"dos\"}");
        pedir(d, "POST", ruta, "{\"contenido\":\"tres\"}").andExpect(jsonPath("$.cargo").value("DIRECTIVA"));
        pedir(d, "POST", ruta, "{\"contenido\":\"  \"}").andExpect(status().isBadRequest());
        pedir(d, "GET", ruta, null).andExpect(jsonPath("$.contenido", hasSize(3)))
                .andExpect(jsonPath("$.contenido[0].contenido").value("tres"))
                .andExpect(jsonPath("$.contenido[1].cargo").value("MIEMBRO"))
                .andExpect(jsonPath("$.contenido[2].cargo").doesNotExist());
    }

    @Test
    void laAsistenciaApareceEnElCalendario() throws Exception {
        long club = club();
        long id = evento(directiva(club), club, "Taller");
        var p = alumno();
        String agenda = "/yo/agenda?desde=2099-05-04&hasta=2099-05-10";
        pedir(p, "PUT", "/eventos/" + id + "/asistentes/yo", null)
                .andExpect(jsonPath("$.evento.asistentes").value(1)).andExpect(jsonPath("$.evento.asisto").value(true));
        pedir(p, "GET", agenda, null).andExpect(jsonPath("$", hasSize(1)));
        pedir(p, "GET", "/yo/agenda?desde=2099-05-11&hasta=2099-05-17", null).andExpect(jsonPath("$", empty()));
        pedir(p, "GET", "/eventos/" + id + "/asistentes", null).andExpect(jsonPath("$[0].id").value(p.id()));
        pedir(p, "DELETE", "/eventos/" + id + "/asistentes/yo", null).andExpect(jsonPath("$.evento.asistentes").value(0));
        pedir(p, "GET", agenda, null).andExpect(jsonPath("$", empty()));
    }

    @Test
    void noSePuedeAsistirAUnEventoPasado() throws Exception {
        long club = club();
        long id = id(enviar(directiva(club), "POST", "/eventos", datosEvento(club, "Ayer", "2020-01-01T10:00:00"), null));
        pedir(alumno(), "PUT", "/eventos/" + id + "/asistentes/yo", null).andExpect(status().isConflict());
    }

    private static final String REVISAR = "/admin/proyectos/%d/revision";

    @Test
    void unProyectoEsPrivadoHastaQueSeAprueba() throws Exception {
        var autor = alumno();
        var otro = alumno();
        long id = id(enviar(autor, "POST", "/proyectos", datosProyecto("Satélite", ""), null)
                .andExpect(jsonPath("$.proyecto.revision").value("PENDIENTE")));
        String ruta = "/publicaciones/" + id;
        String delAutor = "/publicaciones?autorId=" + autor.id();
        pedir(autor, "GET", ruta, null).andExpect(status().isOk());
        pedir(autor, "GET", delAutor, null).andExpect(jsonPath("$.contenido", hasSize(1)));
        for (String r : new String[] {ruta, ruta + "/comentarios", ruta + "/me-gusta"}) {
            pedir(otro, "GET", r, null).andExpect(status().isNotFound());
        }
        pedir(otro, "PUT", ruta + "/me-gusta", null).andExpect(status().isNotFound());
        pedir(otro, "POST", ruta + "/comentarios", "{\"contenido\":\"hola\"}").andExpect(status().isNotFound());
        pedir(otro, "GET", delAutor, null).andExpect(jsonPath("$.contenido", empty()));
        pedir(otro, "GET", delAutor + "&revision=PENDIENTE", null).andExpect(jsonPath("$.contenido", empty()));
        pedir(admin(), "GET", delAutor + "&revision=PENDIENTE", null).andExpect(jsonPath("$.contenido", hasSize(1)));
        pedir(admin(), "GET", delAutor, null).andExpect(jsonPath("$.contenido", empty()));

        pedir(autor, "PUT", REVISAR.formatted(id), "{\"aprobado\":true}").andExpect(status().isForbidden());
        pedir(admin(), "PUT", REVISAR.formatted(id), "{\"aprobado\":true}")
                .andExpect(jsonPath("$.proyecto.revision").value("APROBADO"));
        pedir(admin(), "PUT", REVISAR.formatted(id), "{\"aprobado\":true}").andExpect(status().isConflict());
        pedir(otro, "GET", delAutor, null).andExpect(jsonPath("$.contenido", hasSize(1)));
    }

    @Test
    void unRechazoLlevaMotivoYSePuedeCorregir() throws Exception {
        var autor = alumno();
        long id = id(enviar(autor, "POST", "/proyectos", datosProyecto("Borrador", ""), null));
        pedir(admin(), "PUT", REVISAR.formatted(id), "{\"aprobado\":false}").andExpect(status().isBadRequest());
        pedir(admin(), "PUT", REVISAR.formatted(id), "{\"aprobado\":false,\"motivo\":\"Falta el objetivo\"}")
                .andExpect(jsonPath("$.proyecto.motivoRechazo").value("Falta el objetivo"));
        enviar(autor, "PUT", "/proyectos/" + id, datosProyecto("Versión final", ""), null)
                .andExpect(jsonPath("$.proyecto.revision").value("PENDIENTE"))
                .andExpect(jsonPath("$.proyecto.motivoRechazo").isEmpty());
    }

    @Test
    void soloCambiarElContenidoVuelveARevision() throws Exception {
        var autor = alumno();
        long id = proyecto(autor, "Huerto", "");
        enviar(autor, "PUT", "/proyectos/" + id, datosProyecto("Huerto", ",\"estado\":\"CERRADO\""), null)
                .andExpect(jsonPath("$.proyecto.revision").value("APROBADO"));
        enviar(autor, "PUT", "/proyectos/" + id, datosProyecto("Otra cosa", ""), null)
                .andExpect(jsonPath("$.proyecto.revision").value("PENDIENTE"));
        enviar(admin(), "POST", "/proyectos", datosProyecto("Institucional", ""), null)
                .andExpect(jsonPath("$.proyecto.revision").value("APROBADO"));
    }
}
