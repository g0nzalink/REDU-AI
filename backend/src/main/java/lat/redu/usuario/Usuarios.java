package lat.redu.usuario;

import java.util.List;
import lat.redu.compartido.errores.ReduException;
import lat.redu.compartido.web.Textos;
import lat.redu.imagenes.AlmacenImagenes;
import lat.redu.imagenes.Imagen;
import lat.redu.usuario.internal.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Puerta de entrada al módulo para el resto de la aplicación. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class Usuarios {
    private final UsuarioRepository repositorio;
    private final AlmacenImagenes imagenes;

    public Usuario obtener(Long id) {
        return repositorio.findById(id).orElseThrow(() -> ReduException.noEncontrado("No encontramos a ese usuario."));
    }

    public Page<Usuario> buscar(String busqueda, Pageable pagina) {
        return repositorio.buscar(Textos.patron(busqueda), pagina);
    }

    public List<Long> idsAdministradores() {
        return repositorio.idsPorRol(Rol.ADMINISTRADOR);
    }

    @Transactional
    public Usuario editarPerfil(Long id, String username, String descripcion) {
        var usuario = obtener(id);
        if (repositorio.existsByUsernameIgnoreCaseAndIdNot(username.strip(), id)) {
            throw ReduException.conflicto("Ese nombre de usuario ya está en uso.");
        }
        usuario.editarPerfil(username, descripcion);
        return usuario;
    }

    @Transactional
    public Usuario cambiarFoto(Long id, Imagen imagen) {
        var usuario = obtener(id);
        String anterior = usuario.getFotoUrl();
        usuario.cambiarFoto(imagenes.guardar(imagen));
        imagenes.eliminar(anterior);
        return usuario;
    }
}
