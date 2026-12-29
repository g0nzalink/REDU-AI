package lat.redu.compartido.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import lat.redu.compartido.web.UsuarioActual;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Documentación interactiva en /api/docs, con botón "Authorize" para pegar el token de sesión. */
@Configuration
class DocumentacionConfig {
    private static final String SESION = "sesion";

    static {
        // Sale del token, no de la petición: no debe figurar como parámetro.
        SpringDocUtils.getConfig().addRequestWrapperToIgnore(UsuarioActual.class);
    }

    @Bean
    OpenAPI documentacion() {
        return new OpenAPI()
                .info(new Info().title("RedU").version("v1").description(
                        "Entra con POST /api/v1/auth/sesion, copia el token y pégalo en Authorize."))
                .components(new Components().addSecuritySchemes(SESION,
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(SESION));
    }
}
