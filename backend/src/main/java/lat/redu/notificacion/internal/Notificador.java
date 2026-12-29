package lat.redu.notificacion.internal;

import static lat.redu.notificacion.internal.TipoNotificacion.ASISTENCIA;
import static lat.redu.notificacion.internal.TipoNotificacion.COMENTARIO;
import static lat.redu.notificacion.internal.TipoNotificacion.EVENTO_CANCELADO;
import static lat.redu.notificacion.internal.TipoNotificacion.EVENTO_EDITADO;
import static lat.redu.notificacion.internal.TipoNotificacion.EVENTO_NUEVO;
import static lat.redu.notificacion.internal.TipoNotificacion.ME_GUSTA;
import static lat.redu.notificacion.internal.TipoNotificacion.PROYECTO_APROBADO;
import static lat.redu.notificacion.internal.TipoNotificacion.PROYECTO_POR_REVISAR;
import static lat.redu.notificacion.internal.TipoNotificacion.PROYECTO_RECHAZADO;

import java.util.List;
import java.util.Map;
import lat.redu.club.Clubes;
import lat.redu.club.Relacion;
import lat.redu.publicacion.EventoPublicacion;
import lat.redu.tiemporeal.AvisoTiempoReal;
import lat.redu.usuario.Usuarios;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Convierte lo que pasa en las publicaciones en avisos. Corre en segundo plano, después de que la acción
 * se confirmó: quien da un me gusta no espera a que se escriban las notificaciones.
 */
@Component
@RequiredArgsConstructor
class Notificador {
    private final NotificacionRepository repositorio;
    private final Usuarios usuarios;
    private final Clubes clubes;
    private final ApplicationEventPublisher eventos;

    @ApplicationModuleListener
    void on(EventoPublicacion hecho) {
        switch (hecho) {
            case EventoPublicacion.MeGusta h ->
                    avisar(h, List.of(h.autorId()), ME_GUSTA, "A %s le gustó «%s»".formatted(actor(h), h.titulo()));
            case EventoPublicacion.Comentada h ->
                    avisar(h, List.of(h.autorId()), COMENTARIO, "%s comentó en «%s»".formatted(actor(h), h.titulo()));
            case EventoPublicacion.EventoCreado h ->
                    avisar(h, clubes.idsPorRelacion(h.clubId(), Relacion.SEGUIDOR), EVENTO_NUEVO,
                            "%s publicó un evento: «%s»".formatted(h.clubNombre(), h.titulo()));
            case EventoPublicacion.EventoEditado h ->
                    avisar(h, h.asistentes(), EVENTO_EDITADO, "Cambió un evento al que asistes: «%s»".formatted(h.titulo()));
            case EventoPublicacion.EventoCancelado h ->
                    avisar(h, h.asistentes(), EVENTO_CANCELADO, "Se canceló «%s»".formatted(h.titulo()));
            case EventoPublicacion.ProyectoPorRevisar h ->
                    avisar(h, usuarios.idsAdministradores(), PROYECTO_POR_REVISAR, "%s envió un proyecto a revisión: «%s»".formatted(actor(h), h.titulo()));
            case EventoPublicacion.ProyectoAprobado h ->
                    avisar(h, List.of(h.autorId()), PROYECTO_APROBADO, "Tu proyecto «%s» fue aprobado y ya es público".formatted(h.titulo()));
            case EventoPublicacion.ProyectoRechazado h ->
                    avisar(h, List.of(h.autorId()), PROYECTO_RECHAZADO, "Tu proyecto «%s» necesita cambios: %s".formatted(h.titulo(), h.motivo()));
            case EventoPublicacion.AsistenciaConfirmada h ->
                    avisar(h, clubes.idsPorRelacion(h.clubId(), Relacion.DIRECTIVA), ASISTENCIA,
                            "%s asistirá a «%s»".formatted(actor(h), h.titulo()));
            case EventoPublicacion.AsistenciaRetirada h ->
                    avisar(h, clubes.idsPorRelacion(h.clubId(), Relacion.DIRECTIVA), ASISTENCIA,
                            "%s ya no asistirá a «%s»".formatted(actor(h), h.titulo()));
        }
    }

    private String actor(EventoPublicacion hecho) {
        return usuarios.obtener(hecho.actorId()).getUsername();
    }

    private void avisar(EventoPublicacion hecho, List<Long> destinatarios, TipoNotificacion tipo, String mensaje) {
        Long enlace = tipo == EVENTO_CANCELADO ? null : hecho.publicacionId();
        var avisos = destinatarios.stream().distinct().filter(id -> !id.equals(hecho.actorId()))
                .map(id -> new Notificacion(id, tipo, mensaje, enlace)).toList();
        repositorio.saveAll(avisos);
        avisos.forEach(n -> eventos.publishEvent(new AvisoTiempoReal(n.getUsuarioId(),
                AvisoTiempoReal.Tipo.NOTIFICACION, Map.of("id", n.getId(), "mensaje", mensaje))));
    }
}
