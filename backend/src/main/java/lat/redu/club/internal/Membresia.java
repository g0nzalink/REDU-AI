package lat.redu.club.internal;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lat.redu.club.Club;
import lat.redu.club.Relacion;
import lat.redu.usuario.Usuario;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Una persona puede tener varias relaciones con el mismo club (seguirlo y, además, ser directiva). */
@Entity
@Table(name = "membresias")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Membresia {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "club_id")
    private Club club;
    @Enumerated(EnumType.STRING)
    private Relacion relacion;
    private LocalDate desde;

    public Membresia(Usuario usuario, Club club, Relacion relacion, LocalDate desde) {
        this.usuario = usuario;
        this.club = club;
        this.relacion = relacion;
        this.desde = desde;
    }
}
