package lat.redu.notificacion.internal;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "notificaciones")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Notificacion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long usuarioId;
    @Enumerated(EnumType.STRING)
    private TipoNotificacion tipo;
    private String mensaje;
    /** A dónde lleva; null si lo que la originó ya no existe. */
    private Long publicacionId;
    private boolean leida;
    private Instant creadaEn;

    Notificacion(Long usuarioId, TipoNotificacion tipo, String mensaje, Long publicacionId) {
        this.usuarioId = usuarioId;
        this.tipo = tipo;
        this.mensaje = mensaje;
        this.publicacionId = publicacionId;
        this.creadaEn = Instant.now();
    }
}
