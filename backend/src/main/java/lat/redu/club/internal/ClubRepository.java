package lat.redu.club.internal;

import java.util.List;
import lat.redu.club.Club;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ClubRepository extends JpaRepository<Club, Long> {
    boolean existsByEmailOrNombreIgnoreCase(String email, String nombre);

    @Query("""
            select c from Club c
            where sin_tildes(c.nombre) like sin_tildes(:patron) escape '!'
               or sin_tildes(c.descripcion) like sin_tildes(:patron) escape '!'
               or c.email like :patron escape '!'
            order by lower(c.nombre)
            """)
    List<Club> buscar(String patron);
}
