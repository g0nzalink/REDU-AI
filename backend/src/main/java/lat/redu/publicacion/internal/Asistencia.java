package lat.redu.publicacion.internal;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "asistencias")
@IdClass(ReaccionId.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Asistencia {
    @Id
    private Long publicacionId;
    @Id
    private Long usuarioId;
    private Instant creadaEn;
}
