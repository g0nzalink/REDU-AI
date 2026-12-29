package lat.redu.chat.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import lat.redu.usuario.Usuario;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Los participantes se guardan ordenados por id, así cada pareja tiene exactamente una conversación. */
@Entity
@Table(name = "conversaciones")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Conversacion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_a_id")
    private Usuario usuarioA;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_b_id")
    private Usuario usuarioB;
    /** Id del último mensaje que vio cada participante. */
    @Column(name = "leido_a")
    private long leidoA;
    @Column(name = "leido_b")
    private long leidoB;
    private Instant creadaEn;

    public boolean participa(Long usuarioId) {
        return usuarioA.getId().equals(usuarioId) || usuarioB.getId().equals(usuarioId);
    }

    public Usuario otro(Long usuarioId) {
        return usuarioA.getId().equals(usuarioId) ? usuarioB : usuarioA;
    }
}
