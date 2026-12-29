package lat.redu.imagenes.internal;

import com.cloudinary.Cloudinary;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import lat.redu.imagenes.AlmacenImagenes;
import lat.redu.imagenes.Imagen;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** Se activa al definir CLOUDINARY_URL. */
@Slf4j
@RequiredArgsConstructor
class AlmacenCloudinary implements AlmacenImagenes {
    private static final Pattern ID_PUBLICO = Pattern.compile("/(redu/[0-9a-f-]{36})\\.");
    private final Cloudinary cloudinary;

    @Override
    public String guardar(Imagen imagen) {
        try {
            var resultado = cloudinary.uploader().upload(imagen.datos(),
                    Map.of("public_id", "redu/" + UUID.randomUUID(), "resource_type", "image"));
            return resultado.get("secure_url").toString();
        } catch (IOException e) {
            throw new IllegalStateException("Cloudinary rechazó la imagen", e);
        }
    }

    @Override
    public void eliminar(String url) {
        if (url == null) return;
        var m = ID_PUBLICO.matcher(url);
        if (!m.find()) return;
        try {
            cloudinary.uploader().destroy(m.group(1), Map.of());
        } catch (IOException e) {
            log.warn("No se pudo borrar {} de Cloudinary", url, e);
        }
    }
}
