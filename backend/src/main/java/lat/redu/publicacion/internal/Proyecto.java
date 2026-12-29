package lat.redu.publicacion.internal;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.Collection;
import lat.redu.publicacion.Etiqueta;
import lat.redu.usuario.Usuario;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "proyectos")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Proyecto extends Publicacion {
    /** Cuántas personas busca el equipo. */
    private int capacidad;
    @Enumerated(EnumType.STRING)
    private EstadoProyecto estado;
    /** Último día de la convocatoria; opcional. */
    private LocalDate cierre;

    public Proyecto(Usuario autor, String titulo, String descripcion, Collection<Etiqueta> etiquetas,
                    int capacidad, LocalDate cierre) {
        super(autor, titulo, descripcion, etiquetas);
        this.capacidad = capacidad;
        this.cierre = cierre;
        this.estado = EstadoProyecto.ACTIVO;
    }

    public void editar(String titulo, String descripcion, Collection<Etiqueta> etiquetas,
                       int capacidad, EstadoProyecto estado, LocalDate cierre) {
        super.editar(titulo, descripcion, etiquetas);
        this.capacidad = capacidad;
        this.estado = estado;
        this.cierre = cierre;
    }

    /** Pasada la fecha de cierre el proyecto se muestra cerrado, sin depender de una tarea programada. */
    public EstadoProyecto estadoAl(LocalDate hoy) {
        return cierre != null && cierre.isBefore(hoy) ? EstadoProyecto.CERRADO : estado;
    }
}
