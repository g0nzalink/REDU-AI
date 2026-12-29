package lat.redu.imagenes.internal;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface ImagenRepository extends JpaRepository<ImagenGuardada, UUID> {
    @Modifying
    @Query("delete from ImagenGuardada i where i.id = :id")
    void borrar(UUID id);
}
