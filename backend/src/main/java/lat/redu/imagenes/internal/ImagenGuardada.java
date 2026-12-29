package lat.redu.imagenes.internal;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "imagenes")
@Getter
@NoArgsConstructor
public class ImagenGuardada implements Persistable<UUID> {
    @Id
    private UUID id;
    private String tipo;
    private byte[] datos;
    private Instant creadaEn;

    ImagenGuardada(String tipo, byte[] datos) {
        this.id = UUID.randomUUID();
        this.tipo = tipo;
        this.datos = datos;
        this.creadaEn = Instant.now();
    }

    /** El id se asigna aquí y las imágenes nunca se modifican: guardar siempre es insertar. */
    @Override
    public boolean isNew() {
        return true;
    }
}
