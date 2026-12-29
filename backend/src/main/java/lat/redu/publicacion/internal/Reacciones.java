package lat.redu.publicacion.internal;

import java.util.List;
import lat.redu.usuario.Usuario;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** Me gusta y asistencias. Las escrituras son idempotentes incluso con peticiones simultáneas. */
public interface Reacciones extends Repository<MeGusta, ReaccionId> {

    @Modifying
    @Query(value = """
            insert into me_gusta (publicacion_id, usuario_id, creada_en) values (:publicacionId, :usuarioId, now())
            on conflict do nothing""", nativeQuery = true)
    int darMeGusta(Long publicacionId, Long usuarioId);

    @Modifying
    @Query("delete from MeGusta r where r.publicacionId = :publicacionId and r.usuarioId = :usuarioId")
    int quitarMeGusta(Long publicacionId, Long usuarioId);

    @Modifying
    @Query(value = """
            insert into asistencias (publicacion_id, usuario_id, creada_en) values (:publicacionId, :usuarioId, now())
            on conflict do nothing""", nativeQuery = true)
    int asistir(Long publicacionId, Long usuarioId);

    @Modifying
    @Query("delete from Asistencia r where r.publicacionId = :publicacionId and r.usuarioId = :usuarioId")
    int dejarDeAsistir(Long publicacionId, Long usuarioId);

    @Query("select u from Usuario u, MeGusta r where r.usuarioId = u.id and r.publicacionId = :publicacionId order by r.creadaEn desc")
    List<Usuario> quienesDieronMeGusta(Long publicacionId);

    @Query("select u from Usuario u, Asistencia r where r.usuarioId = u.id and r.publicacionId = :publicacionId order by r.creadaEn")
    List<Usuario> asistentes(Long publicacionId);

    @Query("select r.usuarioId from Asistencia r where r.publicacionId = :publicacionId")
    List<Long> idsAsistentes(Long publicacionId);

    /** Todos los contadores de una página de resultados en una sola consulta. */
    @Query("""
            select p.id as id,
                   (select count(r) from MeGusta r where r.publicacionId = p.id) as meGusta,
                   (select count(r) from MeGusta r where r.publicacionId = p.id and r.usuarioId = :usuarioId) as mio,
                   (select count(c) from Comentario c where c.publicacion.id = p.id) as comentarios,
                   (select count(r) from Asistencia r where r.publicacionId = p.id) as asistentes,
                   (select count(r) from Asistencia r where r.publicacionId = p.id and r.usuarioId = :usuarioId) as asisto
            from Publicacion p where p.id in :ids
            """)
    List<Metricas> metricas(List<Long> ids, Long usuarioId);

    interface Metricas {
        Long getId();

        long getMeGusta();

        long getMio();

        long getComentarios();

        long getAsistentes();

        long getAsisto();
    }
}
