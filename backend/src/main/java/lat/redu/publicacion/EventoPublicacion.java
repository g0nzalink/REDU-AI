package lat.redu.publicacion;

import java.util.List;

/** Hechos que otros módulos pueden querer saber. Llevan ids, nunca entidades. */
public sealed interface EventoPublicacion {
    Long publicacionId();

    /** Quien realizó la acción; no necesita que se le avise de lo que acaba de hacer. */
    Long actorId();

    String titulo();

    record MeGusta(Long publicacionId, Long actorId, String titulo, Long autorId) implements EventoPublicacion {}

    record Comentada(Long publicacionId, Long actorId, String titulo, Long autorId) implements EventoPublicacion {}

    record EventoCreado(Long publicacionId, Long actorId, String titulo, Long clubId, String clubNombre) implements EventoPublicacion {}

    record EventoEditado(Long publicacionId, Long actorId, String titulo, List<Long> asistentes) implements EventoPublicacion {}

    record EventoCancelado(Long publicacionId, Long actorId, String titulo, List<Long> asistentes) implements EventoPublicacion {}

    record ProyectoPorRevisar(Long publicacionId, Long actorId, String titulo) implements EventoPublicacion {}

    record ProyectoAprobado(Long publicacionId, Long actorId, String titulo, Long autorId) implements EventoPublicacion {}

    record ProyectoRechazado(Long publicacionId, Long actorId, String titulo, Long autorId, String motivo) implements EventoPublicacion {}

    record AsistenciaConfirmada(Long publicacionId, Long actorId, String titulo, Long clubId) implements EventoPublicacion {}

    record AsistenciaRetirada(Long publicacionId, Long actorId, String titulo, Long clubId) implements EventoPublicacion {}
}
