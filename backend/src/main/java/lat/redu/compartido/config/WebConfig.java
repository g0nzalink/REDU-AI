package lat.redu.compartido.config;

import java.io.IOException;
import java.time.Clock;
import java.time.ZoneId;
import java.util.List;
import lat.redu.compartido.web.UsuarioActual;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.MethodParameter;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

@Configuration
class WebConfig implements WebMvcConfigurer {

    /** Los eventos usan la hora local del campus, así que "hoy" también debe serlo. */
    @Bean
    Clock reloj(@Value("${redu.zona-horaria:America/Lima}") ZoneId zona) {
        return Clock.system(zona);
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(new ResolvedorUsuarioActual());
    }

    /** Sirve el frontend compilado; cualquier ruta que no sea un archivo devuelve index.html (SPA). */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/assets/**")
                .addResourceLocations("classpath:/static/assets/")
                .setCacheControl(CacheControl.maxAge(java.time.Duration.ofDays(365)).immutable());
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/")
                .setCacheControl(CacheControl.noCache())
                .resourceChain(false)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String ruta, Resource base) throws IOException {
                        Resource pedido = super.getResource(ruta, base);
                        if (pedido != null) return pedido;
                        boolean esDeServidor = ruta.startsWith("api/") || ruta.startsWith("actuator/") || ruta.contains(".");
                        return esDeServidor ? null : super.getResource("index.html", base);
                    }
                });
    }

    @Override
    public void addViewControllers(org.springframework.web.servlet.config.annotation.ViewControllerRegistry registry) {
        registry.addViewController("/").setViewName("forward:/index.html");
    }

    private static final class ResolvedorUsuarioActual implements HandlerMethodArgumentResolver {
        @Override
        public boolean supportsParameter(MethodParameter p) {
            return p.getParameterType() == UsuarioActual.class;
        }

        @Override
        public Object resolveArgument(MethodParameter p, ModelAndViewContainer m, NativeWebRequest r, WebDataBinderFactory b) {
            var auth = (JwtAuthenticationToken) SecurityContextHolder.getContext().getAuthentication();
            return new UsuarioActual(Long.valueOf(auth.getToken().getSubject()),
                    "ADMINISTRADOR".equals(auth.getToken().getClaimAsString("rol")));
        }
    }
}
