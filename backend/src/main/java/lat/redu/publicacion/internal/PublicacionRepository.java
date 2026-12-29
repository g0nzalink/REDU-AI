package lat.redu.publicacion.internal;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface PublicacionRepository extends JpaRepository<Publicacion, Long>, JpaSpecificationExecutor<Publicacion> {
    @Override
    @EntityGraph(attributePaths = "autor")
    Page<Publicacion> findAll(Specification<Publicacion> filtro, Pageable pagina);

    @Query("select e from Evento e join fetch e.autor join fetch e.club where e.fecha >= :desde order by e.fecha, e.id")
    List<Evento> proximos(LocalDateTime desde, Pageable limite);

    /** Eventos a los que asiste una persona, para su calendario. */
    @Query("""
            select e from Evento e join fetch e.autor join fetch e.club
            where e.fecha >= :desde and e.fecha < :hasta
              and e.id in (select r.publicacionId from Asistencia r where r.usuarioId = :usuarioId)
            order by e.fecha, e.id
            """)
    List<Evento> agenda(Long usuarioId, LocalDateTime desde, LocalDateTime hasta);

    @Query("select e from Evento e where e.club.id = :clubId")
    List<Evento> delClub(Long clubId);
}
