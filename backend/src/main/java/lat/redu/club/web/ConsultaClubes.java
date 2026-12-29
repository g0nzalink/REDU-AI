package lat.redu.club.web;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lat.redu.club.Club;
import lat.redu.club.Clubes;
import lat.redu.club.Relacion;
import lat.redu.club.internal.Membresia;
import lat.redu.club.internal.MembresiaRepository;
import lat.redu.compartido.web.UsuarioActual;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Arma las vistas con un número fijo de consultas, sin importar cuántos clubes haya. */
@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
class ConsultaClubes {
    private final Clubes clubes;
    private final MembresiaRepository membresias;

    List<ClubVista> buscar(String q, UsuarioActual yo) {
        return vistas(clubes.buscar(q), yo);
    }

    ClubVista ver(Long id, UsuarioActual yo) {
        var club = clubes.obtener(id);
        var mias = membresias.findByUsuarioId(yo.id()).stream()
                .filter(m -> m.getClub().getId().equals(id))
                .map(Membresia::getRelacion).collect(Collectors.toSet());
        return ClubVista.de(club, membresias.countByClubIdAndRelacion(id, Relacion.SEGUIDOR), mias, yo.esAdmin());
    }

    /** Clubes con los que alguien tiene relación; {@code misRelaciones} se refiere a esa persona. */
    List<ClubVista> deUsuario(Long usuarioId) {
        var suyas = relaciones(usuarioId);
        var seguidores = seguidores();
        return membresias.findByUsuarioId(usuarioId).stream().map(Membresia::getClub).distinct()
                .sorted((a, b) -> a.getNombre().compareToIgnoreCase(b.getNombre()))
                .map(c -> ClubVista.de(c, seguidores.getOrDefault(c.getId(), 0L), suyas.get(c.getId()), false)).toList();
    }

    private List<ClubVista> vistas(List<Club> lista, UsuarioActual yo) {
        var mias = relaciones(yo.id());
        var seguidores = seguidores();
        return lista.stream().map(c -> ClubVista.de(c, seguidores.getOrDefault(c.getId(), 0L),
                mias.getOrDefault(c.getId(), Set.of()), yo.esAdmin())).toList();
    }

    private Map<Long, Set<Relacion>> relaciones(Long usuarioId) {
        return membresias.findByUsuarioId(usuarioId).stream().collect(Collectors.groupingBy(
                m -> m.getClub().getId(), Collectors.mapping(Membresia::getRelacion, Collectors.toSet())));
    }

    private Map<Long, Long> seguidores() {
        return membresias.contar(Relacion.SEGUIDOR).stream()
                .collect(Collectors.toMap(MembresiaRepository.Conteo::getClubId, MembresiaRepository.Conteo::getTotal));
    }
}
