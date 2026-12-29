package lat.redu.club.internal;

import java.util.Collection;
import java.util.List;
import lat.redu.club.Relacion;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface MembresiaRepository extends JpaRepository<Membresia, Long> {
    boolean existsByUsuarioIdAndClubIdAndRelacion(Long usuarioId, Long clubId, Relacion relacion);

    @EntityGraph(attributePaths = "club")
    List<Membresia> findByUsuarioId(Long usuarioId);

    @EntityGraph(attributePaths = "club")
    List<Membresia> findByUsuarioIdAndRelacion(Long usuarioId, Relacion relacion);

    @EntityGraph(attributePaths = "usuario")
    List<Membresia> findByClubIdAndRelacionOrderByDesdeAscIdAsc(Long clubId, Relacion relacion);

    @Query("select m.usuario.id from Membresia m where m.club.id = :clubId and m.relacion = :relacion")
    List<Long> usuarios(Long clubId, Relacion relacion);

    List<Membresia> findByClubIdAndUsuarioIdIn(Long clubId, Collection<Long> usuarioIds);

    @Query("select m.club.id as clubId, count(m) as total from Membresia m where m.relacion = :relacion group by m.club.id")
    List<Conteo> contar(Relacion relacion);

    long countByClubIdAndRelacion(Long clubId, Relacion relacion);

    @Modifying
    @Query("delete from Membresia m where m.usuario.id = :usuarioId and m.club.id = :clubId and m.relacion = :relacion")
    int borrar(Long usuarioId, Long clubId, Relacion relacion);

    @Modifying
    @Query("delete from Membresia m where m.club.id = :clubId")
    void borrarDelClub(Long clubId);

    interface Conteo {
        Long getClubId();

        long getTotal();
    }
}
