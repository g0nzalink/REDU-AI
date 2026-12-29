package lat.redu.imagenes;

import java.io.IOException;
import java.io.UncheckedIOException;
import lat.redu.compartido.errores.ReduException;
import org.springframework.web.multipart.MultipartFile;

/** Imagen verificada por su contenido, no por la extensión ni el tipo que declara el cliente. */
public record Imagen(byte[] datos, String tipo) {

    public static Imagen de(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) throw ReduException.invalido("Elige una imagen.");
        try {
            byte[] datos = archivo.getBytes();
            return new Imagen(datos, detectar(datos));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String detectar(byte[] d) {
        if (empieza(d, 0, 0x89, 'P', 'N', 'G')) return "image/png";
        if (empieza(d, 0, 0xFF, 0xD8, 0xFF)) return "image/jpeg";
        if (empieza(d, 0, 'R', 'I', 'F', 'F') && empieza(d, 8, 'W', 'E', 'B', 'P')) return "image/webp";
        throw ReduException.invalido("Formato no admitido. Usa una imagen JPG, PNG o WebP.");
    }

    private static boolean empieza(byte[] d, int desde, int... firma) {
        if (d.length < desde + firma.length) return false;
        for (int i = 0; i < firma.length; i++) {
            if ((d[desde + i] & 0xFF) != firma[i]) return false;
        }
        return true;
    }
}
