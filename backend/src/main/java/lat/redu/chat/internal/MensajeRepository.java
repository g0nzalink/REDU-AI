package lat.redu.chat.internal;

import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MensajeRepository extends JpaRepository<Mensaje, Long> {
    List<Mensaje> findByConversacionIdAndIdLessThanOrderByIdDesc(Long conversacionId, Long antesDe, Limit limite);

    @Query("select coalesce(max(m.id), 0) from Mensaje m where m.conversacionId = :conversacionId")
    long ultimoId(Long conversacionId);

    @Query("select m from Mensaje m where m.id in (select max(x.id) from Mensaje x where x.conversacionId in :ids group by x.conversacionId)")
    List<Mensaje> ultimos(List<Long> ids);

    @Query("""
            select m.conversacionId as conversacionId, count(m) as total
            from Mensaje m, Conversacion c
            where c.id = m.conversacionId and m.autorId <> :usuarioId
              and ((c.usuarioA.id = :usuarioId and m.id > c.leidoA) or (c.usuarioB.id = :usuarioId and m.id > c.leidoB))
            group by m.conversacionId
            """)
    List<SinLeer> sinLeer(Long usuarioId);

    interface SinLeer {
        Long getConversacionId();

        long getTotal();
    }
}
