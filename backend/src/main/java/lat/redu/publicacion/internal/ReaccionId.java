package lat.redu.publicacion.internal;

import java.io.Serializable;

/** Una persona reacciona como mucho una vez a cada publicación: el par es la clave. */
public record ReaccionId(Long publicacionId, Long usuarioId) implements Serializable {
}
