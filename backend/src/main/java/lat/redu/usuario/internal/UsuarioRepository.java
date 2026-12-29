package lat.redu.usuario.internal;

import java.util.List;
import java.util.Optional;
import lat.redu.usuario.Rol;
import lat.redu.usuario.Usuario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCaseAndIdNot(String username, Long id);

    @Query("select u.id from Usuario u where u.rol = :rol")
    List<Long> idsPorRol(Rol rol);

    /** Los administradores no aparecen en el directorio, igual que en la versión original. */
    @Query("""
            select u from Usuario u
            where u.rol <> lat.redu.usuario.Rol.ADMINISTRADOR
              and (sin_tildes(u.username) like sin_tildes(:patron) escape '!'
                or u.email like :patron escape '!'
                or sin_tildes(coalesce(u.descripcion, '')) like sin_tildes(:patron) escape '!')
            """)
    Page<Usuario> buscar(String patron, Pageable pagina);
}
