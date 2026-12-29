package lat.redu.imagenes.internal;

import java.util.UUID;
import lat.redu.imagenes.AlmacenImagenes;
import lat.redu.imagenes.Imagen;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

/** Opción por defecto: funciona sin cuentas externas y sobrevive a los reinicios del contenedor. */
@RequiredArgsConstructor
class AlmacenBaseDatos implements AlmacenImagenes {
    private static final String RUTA = "/api/v1/imagenes/";
    private final ImagenRepository repositorio;

    @Override
    @Transactional
    public String guardar(Imagen imagen) {
        return RUTA + repositorio.save(new ImagenGuardada(imagen.tipo(), imagen.datos())).getId();
    }

    @Override
    @Transactional
    public void eliminar(String url) {
        if (url != null && url.startsWith(RUTA)) {
            repositorio.borrar(UUID.fromString(url.substring(RUTA.length())));
        }
    }
}
