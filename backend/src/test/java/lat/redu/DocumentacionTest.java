package lat.redu;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;

class DocumentacionTest extends PruebaApi {

    @Test
    void laDocumentacionSeVeSinSesion() throws Exception {
        mvc.perform(get("/api/docs")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/api/swagger-ui/index.html")).andExpect(status().isOk());
        mvc.perform(get("/api/openapi")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.sesion.scheme").value("bearer"))
                .andExpect(jsonPath("$.paths['/api/v1/yo'].get.parameters").doesNotExist());
    }
}
