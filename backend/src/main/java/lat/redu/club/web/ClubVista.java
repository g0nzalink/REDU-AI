package lat.redu.club.web;

import java.util.Set;
import lat.redu.club.Club;
import lat.redu.club.Relacion;

record ClubVista(Long id, String email, String nombre, String descripcion, String logoUrl,
                 long seguidores, Set<Relacion> misRelaciones, boolean puedoGestionar) {
    static ClubVista de(Club c, long seguidores, Set<Relacion> relaciones, boolean admin) {
        return new ClubVista(c.getId(), c.getEmail(), c.getNombre(), c.getDescripcion(), c.getLogoUrl(),
                seguidores, relaciones, admin || relaciones.contains(Relacion.DIRECTIVA));
    }
}
