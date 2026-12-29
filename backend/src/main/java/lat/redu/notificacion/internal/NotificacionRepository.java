package lat.redu.notificacion.internal;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/** Todas las operaciones filtran por dueño: nadie puede leer ni marcar avisos ajenos. */
public interface NotificacionRepository extends JpaRepository<Notificacion, Long> {
    @Query("select n from Notificacion n where n.usuarioId = :usuarioId and (:soloSinLeer = false or n.leida = false)")
    Page<Notificacion> listar(Long usuarioId, boolean soloSinLeer, Pageable pagina);

    long countByUsuarioIdAndLeidaFalse(Long usuarioId);

    @Modifying
    @Query("update Notificacion n set n.leida = true where n.id = :id and n.usuarioId = :usuarioId")
    int marcarLeida(Long id, Long usuarioId);

    @Modifying
    @Query("update Notificacion n set n.leida = true where n.usuarioId = :usuarioId and n.leida = false")
    void marcarTodas(Long usuarioId);
}
