package lat.redu.compartido.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * @param jwtSecreto clave HMAC; sin ella (o si es corta) la aplicación no arranca
 * @param origenes   orígenes CORS, solo necesarios si el frontend vive en otro dominio
 */
@Validated
@ConfigurationProperties("redu.seguridad")
public record PropiedadesSeguridad(
        @NotNull @Size(min = 32, message = "debe tener al menos 32 caracteres") String jwtSecreto,
        @DefaultValue("24h") Duration jwtDuracion,
        @DefaultValue List<String> origenes) {
}
