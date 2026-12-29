package lat.redu.chat.internal;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface ConversacionRepository extends JpaRepository<Conversacion, Long> {
    @Query("select c from Conversacion c join fetch c.usuarioA a join fetch c.usuarioB b where a.id = :usuarioId or b.id = :usuarioId")
    List<Conversacion> de(Long usuarioId);

    @EntityGraph(attributePaths = {"usuarioA", "usuarioB"})
    Optional<Conversacion> findByUsuarioAIdAndUsuarioBId(Long a, Long b);

    @Modifying
    @Query(value = "insert into conversaciones (usuario_a_id, usuario_b_id, creada_en) values (:a, :b, now()) on conflict do nothing",
            nativeQuery = true)
    void crearSiNoExiste(Long a, Long b);

    /** Nunca retrocede, aunque las confirmaciones de lectura lleguen desordenadas. */
    @Modifying
    @Query(value = """
            update conversaciones set
              leido_a = case when usuario_a_id = :usuarioId then greatest(leido_a, :mensajeId) else leido_a end,
              leido_b = case when usuario_b_id = :usuarioId then greatest(leido_b, :mensajeId) else leido_b end
            where id = :id""", nativeQuery = true)
    void marcarLeido(Long id, Long usuarioId, Long mensajeId);
}
