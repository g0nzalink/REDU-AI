package lat.redu.publicacion.internal;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import lat.redu.club.Club;
import lat.redu.club.ClubEliminado;
import lat.redu.club.Clubes;
import lat.redu.compartido.errores.ReduException;
import lat.redu.compartido.web.UsuarioActual;
import lat.redu.imagenes.AlmacenImagenes;
import lat.redu.imagenes.Imagen;
import lat.redu.publicacion.Etiqueta;
import lat.redu.publicacion.EventoPublicacion;
import lat.redu.usuario.Usuarios;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Casos de uso de eventos y proyectos, con sus reglas de permisos. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class Publicaciones {
    private final PublicacionRepository repositorio;
    private final ComentarioRepository comentarios;
    private final Reacciones reacciones;
    private final Usuarios usuarios;
    private final Clubes clubes;
    private final AlmacenImagenes imagenes;
    private final ApplicationEventPublisher eventos;
    private final Clock reloj;

    public Page<Publicacion> buscar(Filtros filtros, UsuarioActual quien, Pageable pagina) {
        return repositorio.findAll(filtros.comoConsulta(LocalDateTime.now(reloj), quien), pagina);
    }

    /** Lo que alguien no puede ver responde igual que si no existiera. */
    public Publicacion obtener(Long id, UsuarioActual quien) {
        return repositorio.findById(id)
                .filter(p -> p.esPublica() || quien.esAdmin() || p.esDe(quien.id()))
                .orElseThrow(() -> ReduException.noEncontrado("Esta publicación no existe o no está disponible."));
    }

    public List<Evento> proximos(int limite) {
        return repositorio.proximos(LocalDateTime.now(reloj), PageRequest.ofSize(Math.clamp(limite, 1, 20)));
    }

    public List<Evento> agenda(Long usuarioId, LocalDate desde, LocalDate hasta) {
        return repositorio.agenda(usuarioId, desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay());
    }

    @Transactional
    public Evento crearEvento(UsuarioActual quien, Long clubId, String titulo, String descripcion,
                              Collection<Etiqueta> etiquetas, LocalDateTime fecha, String lugar, Imagen imagen) {
        Club club = clubes.obtener(clubId);
        if (!clubes.gestiona(clubId, quien)) {
            throw ReduException.prohibido("Solo la directiva del club puede publicar sus eventos.");
        }
        var evento = new Evento(usuarios.obtener(quien.id()), club, titulo, descripcion, etiquetas, fecha, lugar);
        ponerImagen(evento, imagen);
        repositorio.save(evento);
        eventos.publishEvent(new EventoPublicacion.EventoCreado(evento.getId(), quien.id(), evento.getTitulo(), clubId, club.getNombre()));
        return evento;
    }

    @Transactional
    public Evento editarEvento(UsuarioActual quien, Long id, String titulo, String descripcion,
                               Collection<Etiqueta> etiquetas, LocalDateTime fecha, String lugar, Imagen imagen) {
        var evento = evento(id, quien);
        if (!puedeEditar(evento, quien)) throw ReduException.prohibido("No tienes permiso para editar este evento.");
        evento.editar(titulo, descripcion, etiquetas, fecha, lugar);
        ponerImagen(evento, imagen);
        eventos.publishEvent(new EventoPublicacion.EventoEditado(id, quien.id(), evento.getTitulo(), reacciones.idsAsistentes(id)));
        return evento;
    }

    @Transactional
    public Proyecto crearProyecto(UsuarioActual quien, String titulo, String descripcion,
                                  Collection<Etiqueta> etiquetas, int capacidad, LocalDate cierre, Imagen imagen) {
        var proyecto = new Proyecto(usuarios.obtener(quien.id()), titulo, descripcion, etiquetas, capacidad, cierre);
        ponerImagen(proyecto, imagen);
        if (quien.esAdmin()) proyecto.aprobar();
        repositorio.save(proyecto);
        if (!proyecto.esPublica()) avisarRevision(proyecto, quien);
        return proyecto;
    }

    @Transactional
    public Proyecto editarProyecto(UsuarioActual quien, Long id, String titulo, String descripcion,
                                   Collection<Etiqueta> etiquetas, int capacidad, EstadoProyecto estado,
                                   LocalDate cierre, Imagen imagen) {
        var proyecto = proyecto(id, quien);
        if (!puedeEditar(proyecto, quien)) throw ReduException.prohibido("Solo el autor puede editar este proyecto.");
        boolean otroContenido = imagen != null || proyecto.cambiaContenido(titulo, descripcion, etiquetas);
        proyecto.editar(titulo, descripcion, etiquetas, capacidad, estado, cierre);
        ponerImagen(proyecto, imagen);
        if (otroContenido && !quien.esAdmin()) {
            boolean yaEstabaEnCola = proyecto.getRevision() == Revision.PENDIENTE;
            proyecto.volverARevision();
            if (!yaEstabaEnCola) avisarRevision(proyecto, quien);
        }
        return proyecto;
    }

    @Transactional
    public void revisar(UsuarioActual quien, Long id, boolean aprobado, String motivo) {
        if (!quien.esAdmin()) throw ReduException.prohibido("Solo la administración revisa proyectos.");
        var proyecto = proyecto(id, quien);
        if (proyecto.getRevision() != Revision.PENDIENTE) throw ReduException.conflicto("Este proyecto ya fue revisado.");
        if (!aprobado && (motivo == null || motivo.isBlank())) {
            throw ReduException.invalido("Explica qué debería corregir el autor.");
        }
        Long autorId = proyecto.getAutor().getId();
        if (aprobado) {
            proyecto.aprobar();
            eventos.publishEvent(new EventoPublicacion.ProyectoAprobado(id, quien.id(), proyecto.getTitulo(), autorId));
        } else {
            proyecto.rechazar(motivo);
            eventos.publishEvent(new EventoPublicacion.ProyectoRechazado(id, quien.id(), proyecto.getTitulo(), autorId, proyecto.getMotivoRechazo()));
        }
    }

    private void avisarRevision(Proyecto p, UsuarioActual quien) {
        eventos.publishEvent(new EventoPublicacion.ProyectoPorRevisar(p.getId(), quien.id(), p.getTitulo()));
    }

    @Transactional
    public void eliminar(UsuarioActual quien, Long id) {
        var publicacion = obtener(id, quien);
        if (!puedeEliminar(publicacion, quien)) {
            throw ReduException.prohibido("No tienes permiso para eliminar esta publicación.");
        }
        borrar(publicacion, quien.id());
    }

    /** Se ejecuta en la misma transacción que borra el club, así que o se borra todo o nada. */
    @EventListener
    @Transactional
    public void alEliminarClub(ClubEliminado evento) {
        repositorio.delClub(evento.clubId()).forEach(e -> borrar(e, null));
        repositorio.flush();
    }

    private void borrar(Publicacion publicacion, Long actorId) {
        if (publicacion instanceof Evento) {
            eventos.publishEvent(new EventoPublicacion.EventoCancelado(publicacion.getId(), actorId,
                    publicacion.getTitulo(), reacciones.idsAsistentes(publicacion.getId())));
        }
        imagenes.eliminar(publicacion.getImagenUrl());
        repositorio.delete(publicacion);
    }

    @Transactional
    public void meGusta(UsuarioActual quien, Long id, boolean activo) {
        Long usuarioId = quien.id();
        var p = obtener(id, quien);
        if (!activo) {
            reacciones.quitarMeGusta(id, usuarioId);
        } else if (reacciones.darMeGusta(id, usuarioId) == 1) {
            eventos.publishEvent(new EventoPublicacion.MeGusta(id, usuarioId, p.getTitulo(), p.getAutor().getId()));
        }
    }

    @Transactional
    public void asistencia(UsuarioActual quien, Long id, boolean asiste) {
        Long usuarioId = quien.id();
        var e = evento(id, quien);
        Long clubId = e.getClub().getId();
        if (asiste && e.getFecha().isBefore(LocalDateTime.now(reloj))) {
            throw ReduException.conflicto("Este evento ya pasó.");
        }
        if (asiste && reacciones.asistir(id, usuarioId) == 1) {
            eventos.publishEvent(new EventoPublicacion.AsistenciaConfirmada(id, usuarioId, e.getTitulo(), clubId));
        } else if (!asiste && reacciones.dejarDeAsistir(id, usuarioId) == 1) {
            eventos.publishEvent(new EventoPublicacion.AsistenciaRetirada(id, usuarioId, e.getTitulo(), clubId));
        }
    }

    @Transactional
    public Comentario comentar(UsuarioActual quien, Long id, String contenido) {
        Long usuarioId = quien.id();
        var p = obtener(id, quien);
        var comentario = comentarios.save(new Comentario(p, usuarios.obtener(usuarioId), contenido));
        eventos.publishEvent(new EventoPublicacion.Comentada(id, usuarioId, p.getTitulo(), p.getAutor().getId()));
        return comentario;
    }

    /** Los eventos los edita la directiva del club; los proyectos, solo quien los creó. */
    public boolean puedeEditar(Publicacion p, UsuarioActual quien) {
        return switch (p) {
            case Evento e -> clubes.gestiona(e.getClub().getId(), quien);
            default -> p.esDe(quien.id());
        };
    }

    public boolean puedeEliminar(Publicacion p, UsuarioActual quien) {
        return quien.esAdmin() || puedeEditar(p, quien);
    }

    private Evento evento(Long id, UsuarioActual quien) {
        if (obtener(id, quien) instanceof Evento e) return e;
        throw ReduException.noEncontrado("Ese evento no existe.");
    }

    private Proyecto proyecto(Long id, UsuarioActual quien) {
        if (obtener(id, quien) instanceof Proyecto p) return p;
        throw ReduException.noEncontrado("Ese proyecto no existe.");
    }

    private void ponerImagen(Publicacion p, Imagen imagen) {
        if (imagen == null) return;
        String anterior = p.getImagenUrl();
        p.cambiarImagen(imagenes.guardar(imagen));
        imagenes.eliminar(anterior);
    }
}
