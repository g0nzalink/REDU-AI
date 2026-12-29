package lat.redu.publicacion.internal;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.Collection;
import lat.redu.club.Club;
import lat.redu.publicacion.Etiqueta;
import lat.redu.usuario.Usuario;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "eventos")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Evento extends Publicacion {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "club_id")
    private Club club;
    /** Hora local del campus. */
    private LocalDateTime fecha;
    private String lugar;

    public Evento(Usuario autor, Club club, String titulo, String descripcion, Collection<Etiqueta> etiquetas,
                  LocalDateTime fecha, String lugar) {
        super(autor, titulo, descripcion, etiquetas);
        this.club = club;
        this.fecha = fecha;
        this.lugar = lugar.strip();
    }

    public void editar(String titulo, String descripcion, Collection<Etiqueta> etiquetas, LocalDateTime fecha, String lugar) {
        super.editar(titulo, descripcion, etiquetas);
        this.fecha = fecha;
        this.lugar = lugar.strip();
    }
}
