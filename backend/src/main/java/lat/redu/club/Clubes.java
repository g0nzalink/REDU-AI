package lat.redu.club;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lat.redu.club.internal.ClubRepository;
import lat.redu.club.internal.Membresia;
import lat.redu.club.internal.MembresiaRepository;
import lat.redu.compartido.errores.ReduException;
import lat.redu.compartido.web.Textos;
import lat.redu.compartido.web.UsuarioActual;
import lat.redu.imagenes.AlmacenImagenes;
import lat.redu.imagenes.Imagen;
import lat.redu.usuario.Usuario;
import lat.redu.usuario.Usuarios;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reglas de los clubes y de quién puede gestionarlos. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class Clubes {
    private final ClubRepository clubes;
    private final MembresiaRepository membresias;
    private final Usuarios usuarios;
    private final AlmacenImagenes imagenes;
    private final ApplicationEventPublisher eventos;
    private final Clock reloj;

    public Club obtener(Long id) {
        return clubes.findById(id).orElseThrow(() -> ReduException.noEncontrado("No encontramos ese club."));
    }

    public List<Club> buscar(String busqueda) {
        return clubes.buscar(Textos.patron(busqueda));
    }

    @Transactional
    public Club crear(String email, String nombre, String descripcion) {
        var club = new Club(email, nombre, descripcion);
        if (clubes.existsByEmailOrNombreIgnoreCase(club.getEmail(), club.getNombre())) {
            throw ReduException.conflicto("Ya existe un club con ese correo o nombre.");
        }
        return clubes.save(club);
    }

    @Transactional
    public void eliminar(Long id) {
        var club = obtener(id);
        eventos.publishEvent(new ClubEliminado(id));
        membresias.borrarDelClub(id);
        clubes.delete(club);
        imagenes.eliminar(club.getLogoUrl());
    }

    @Transactional
    public Club cambiarLogo(Long id, UsuarioActual quien, Imagen imagen) {
        exigirGestion(id, quien);
        var club = obtener(id);
        String anterior = club.getLogoUrl();
        club.cambiarLogo(imagenes.guardar(imagen));
        imagenes.eliminar(anterior);
        return club;
    }

    @Transactional
    public void seguir(Long clubId, Long usuarioId) {
        if (!tiene(usuarioId, clubId, Relacion.SEGUIDOR)) agregar(usuarioId, clubId, Relacion.SEGUIDOR);
    }

    @Transactional
    public void dejarDeSeguir(Long clubId, Long usuarioId) {
        membresias.borrar(usuarioId, clubId, Relacion.SEGUIDOR);
    }

    @Transactional
    public void agregarMiembro(Long clubId, Long usuarioId, UsuarioActual quien) {
        exigirGestion(clubId, quien);
        if (tiene(usuarioId, clubId, Relacion.MIEMBRO)) throw ReduException.conflicto("Ya es miembro de este club.");
        agregar(usuarioId, clubId, Relacion.MIEMBRO);
    }

    /** Una persona solo puede estar en la directiva de un club a la vez. */
    @Transactional
    public void designarDirectiva(Long clubId, Long usuarioId, UsuarioActual quien) {
        exigirGestion(clubId, quien);
        membresias.findByUsuarioIdAndRelacion(usuarioId, Relacion.DIRECTIVA).stream().findFirst().ifPresent(m -> {
            throw ReduException.conflicto("Ya es parte de la directiva de " + m.getClub().getNombre() + ".");
        });
        agregar(usuarioId, clubId, Relacion.DIRECTIVA);
    }

    @Transactional
    public void quitar(Long clubId, Long usuarioId, Relacion relacion, UsuarioActual quien) {
        exigirGestion(clubId, quien);
        if (membresias.borrar(usuarioId, clubId, relacion) == 0) {
            throw ReduException.noEncontrado("Esa persona no tiene ese cargo en el club.");
        }
    }

    public boolean gestiona(Long clubId, UsuarioActual quien) {
        return quien.esAdmin() || tiene(quien.id(), clubId, Relacion.DIRECTIVA);
    }

    /** Clubes que esta persona dirige, sin contar los permisos de administrador. */
    public Set<Long> dirigidosPor(Long usuarioId) {
        return membresias.findByUsuarioIdAndRelacion(usuarioId, Relacion.DIRECTIVA).stream()
                .map(m -> m.getClub().getId()).collect(Collectors.toSet());
    }

    public List<Long> idsPorRelacion(Long clubId, Relacion relacion) {
        return membresias.usuarios(clubId, relacion);
    }

    public List<Usuario> personas(Long clubId, Relacion relacion) {
        obtener(clubId);
        return membresias.findByClubIdAndRelacionOrderByDesdeAscIdAsc(clubId, relacion).stream()
                .map(Membresia::getUsuario).toList();
    }

    /** Cargo visible (directiva o miembro) de cada persona en un club; quien no tiene cargo no aparece. */
    public Map<Long, Relacion> cargos(Long clubId, Collection<Long> usuarioIds) {
        return membresias.findByClubIdAndUsuarioIdIn(clubId, usuarioIds).stream()
                .filter(m -> m.getRelacion() != Relacion.SEGUIDOR)
                .collect(Collectors.toMap(m -> m.getUsuario().getId(), Membresia::getRelacion,
                        (a, b) -> a.compareTo(b) >= 0 ? a : b));
    }

    private boolean tiene(Long usuarioId, Long clubId, Relacion relacion) {
        return membresias.existsByUsuarioIdAndClubIdAndRelacion(usuarioId, clubId, relacion);
    }

    private void agregar(Long usuarioId, Long clubId, Relacion relacion) {
        membresias.save(new Membresia(usuarios.obtener(usuarioId), obtener(clubId), relacion, LocalDate.now(reloj)));
    }

    private void exigirGestion(Long clubId, UsuarioActual quien) {
        obtener(clubId);
        if (!gestiona(clubId, quien)) throw ReduException.prohibido("Solo la directiva de este club puede hacer eso.");
    }
}
