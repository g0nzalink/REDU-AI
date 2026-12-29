package lat.redu;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

class ClubesTest extends PruebaApi {

    @Test
    void traeLosClubesDeUtecYBuscaSinTildes() throws Exception {
        pedir(alumno(), "GET", "/clubes?q=fusica", null)
                .andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].nombre").value("Fúsica"));
        pedir(alumno(), "GET", "/clubes?q=%25", null).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void seguirEsIdempotenteYNoAfectaOtrosCargos() throws Exception {
        long club = club();
        var p = directiva(club);
        pedir(p, "PUT", "/clubes/" + club + "/seguidores/yo", null).andExpect(status().isOk());
        pedir(p, "PUT", "/clubes/" + club + "/seguidores/yo", null)
                .andExpect(jsonPath("$.seguidores").value(1)).andExpect(jsonPath("$.misRelaciones", hasItem("SEGUIDOR")));
        pedir(p, "DELETE", "/clubes/" + club + "/seguidores/yo", null)
                .andExpect(jsonPath("$.seguidores").value(0))
                .andExpect(jsonPath("$.puedoGestionar").value(true));
    }

    @Test
    void soloLaDirectivaDeEseClubLoGestiona() throws Exception {
        long mio = club();
        long ajeno = club();
        var directiva = directiva(mio);
        var nuevo = alumno();
        pedir(directiva, "PUT", "/clubes/%d/miembros/%d".formatted(mio, nuevo.id()), null).andExpect(status().isNoContent());
        pedir(directiva, "PUT", "/clubes/%d/miembros/%d".formatted(mio, nuevo.id()), null).andExpect(status().isConflict());
        pedir(directiva, "PUT", "/clubes/%d/miembros/%d".formatted(ajeno, nuevo.id()), null).andExpect(status().isForbidden());
        pedir(directiva, "PUT", "/clubes/%d/directiva/%d".formatted(ajeno, nuevo.id()), null).andExpect(status().isForbidden());
        pedir(nuevo, "PUT", "/clubes/%d/directiva/%d".formatted(mio, nuevo.id()), null).andExpect(status().isForbidden());
        enviar(directiva, "PUT", "/clubes/" + ajeno + "/logo", null, PNG).andExpect(status().isForbidden());
        enviar(directiva, "PUT", "/clubes/" + mio + "/logo", null, PNG).andExpect(status().isOk());
        pedir(directiva, "DELETE", "/clubes/%d/miembros/%d".formatted(mio, nuevo.id()), null).andExpect(status().isNoContent());
        pedir(nuevo, "GET", "/clubes/" + mio + "/miembros", null).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void unaPersonaDirigeUnSoloClub() throws Exception {
        var p = directiva(club());
        pedir(admin(), "PUT", "/clubes/%d/directiva/%d".formatted(club(), p.id()), null).andExpect(status().isConflict());
    }

    @Test
    void dejarLaDirectivaConservaElRolOriginal() throws Exception {
        long club = club();
        var p = directiva(club);
        pedir(admin(), "DELETE", "/clubes/%d/directiva/%d".formatted(club, p.id()), null).andExpect(status().isNoContent());
        pedir(p, "GET", "/yo", null).andExpect(jsonPath("$.rol").value("ALUMNO"));
        pedir(p, "GET", "/clubes/" + club, null).andExpect(jsonPath("$.puedoGestionar").value(false));
    }

    @Test
    void eliminarUnClubBorraSusEventos() throws Exception {
        long club = club();
        long evento = evento(directiva(club), club, "Último evento");
        pedir(alumno(), "DELETE", "/admin/clubes/" + club, null).andExpect(status().isForbidden());
        pedir(admin(), "DELETE", "/admin/clubes/" + club, null).andExpect(status().isNoContent());
        pedir(alumno(), "GET", "/clubes/" + club, null).andExpect(status().isNotFound());
        pedir(alumno(), "GET", "/publicaciones/" + evento, null).andExpect(status().isNotFound());
    }
}
