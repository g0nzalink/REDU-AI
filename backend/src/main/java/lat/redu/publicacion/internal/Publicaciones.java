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

    public Page<Publicacion> buscar(Filtros filtros, Pageable pagina) {
        return repositorio.findAll(filtros.comoConsulta(LocalDateTime.now(reloj)), pagina);
    }

    public Publicacion obtener(Long id) {
        return repositorio.findById(id).orElseThrow(() -> ReduException.noEncontrado("Esta publicación ya no existe."));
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
        var evento = evento(id);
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
        return repositorio.save(proyecto);
    }

    @Transactional
    public Proyecto editarProyecto(UsuarioActual quien, Long id, String titulo, String descripcion,
                                   Collection<Etiqueta> etiquetas, int capacidad, EstadoProyecto estado,
                                   LocalDate cierre, Imagen imagen) {
        if (!(obtener(id) instanceof Proyecto proyecto)) throw ReduException.noEncontrado("Ese proyecto no existe.");
        if (!puedeEditar(proyecto, quien)) throw ReduException.prohibido("Solo el autor puede editar este proyecto.");
        proyecto.editar(titulo, descripcion, etiquetas, capacidad, estado, cierre);
        ponerImagen(proyecto, imagen);
        return proyecto;
    }

    @Transactional
    public void eliminar(UsuarioActual quien, Long id) {
        var publicacion = obtener(id);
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
    public void meGusta(Long usuarioId, Long id, boolean activo) {
        var p = obtener(id);
        if (!activo) {
            reacciones.quitarMeGusta(id, usuarioId);
        } else if (reacciones.darMeGusta(id, usuarioId) == 1) {
            eventos.publishEvent(new EventoPublicacion.MeGusta(id, usuarioId, p.getTitulo(), p.getAutor().getId()));
        }
    }

    @Transactional
    public void asistencia(Long usuarioId, Long id, boolean asiste) {
        var e = evento(id);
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
    public Comentario comentar(Long usuarioId, Long id, String contenido) {
        var p = obtener(id);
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

    private Evento evento(Long id) {
        if (obtener(id) instanceof Evento e) return e;
        throw ReduException.noEncontrado("Ese evento no existe.");
    }

    private void ponerImagen(Publicacion p, Imagen imagen) {
        if (imagen == null) return;
        String anterior = p.getImagenUrl();
        p.cambiarImagen(imagenes.guardar(imagen));
        imagenes.eliminar(anterior);
    }
}
