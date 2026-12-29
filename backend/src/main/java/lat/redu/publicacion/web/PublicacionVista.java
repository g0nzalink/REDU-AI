package lat.redu.publicacion.web;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lat.redu.club.ClubResumen;
import lat.redu.publicacion.Etiqueta;
import lat.redu.publicacion.internal.EstadoProyecto;
import lat.redu.publicacion.internal.Filtros;
import lat.redu.publicacion.internal.Revision;
import lat.redu.usuario.UsuarioResumen;

/** {@code evento} o {@code proyecto} viene relleno según {@code tipo}; el otro es null. */
record PublicacionVista(Long id, Filtros.Tipo tipo, String titulo, String descripcion, String imagenUrl,
                        List<Etiqueta> etiquetas, Instant publicadaEn, Instant modificadaEn, UsuarioResumen autor,
                        long meGusta, boolean leDiMeGusta, long comentarios,
                        boolean puedoEditar, boolean puedoEliminar, DatosEvento evento, DatosProyecto proyecto) {

    record DatosEvento(ClubResumen club, LocalDateTime fecha, String lugar, long asistentes, boolean asisto) {}

    record DatosProyecto(int capacidad, EstadoProyecto estado, LocalDate cierre, Revision revision, String motivoRechazo) {}
}
