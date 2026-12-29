package lat.redu.imagenes.internal;

import com.cloudinary.Cloudinary;
import lat.redu.imagenes.AlmacenImagenes;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ImagenesConfig {
    @Bean
    AlmacenImagenes almacenImagenes(@Value("${redu.cloudinary-url:}") String cloudinaryUrl, ImagenRepository repositorio) {
        return cloudinaryUrl.isBlank()
                ? new AlmacenBaseDatos(repositorio)
                : new AlmacenCloudinary(new Cloudinary(cloudinaryUrl));
    }
}
