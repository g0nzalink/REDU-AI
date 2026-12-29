package lat.redu.chat.internal;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "mensajes")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Mensaje {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long conversacionId;
    private Long autorId;
    private String contenido;
    private Instant enviadoEn;

    Mensaje(Long conversacionId, Long autorId, String contenido) {
        this.conversacionId = conversacionId;
        this.autorId = autorId;
        this.contenido = contenido.strip();
        this.enviadoEn = Instant.now();
    }
}
