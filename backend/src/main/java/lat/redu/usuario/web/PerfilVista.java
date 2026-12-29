package lat.redu.usuario.web;

import lat.redu.usuario.Carrera;
import lat.redu.usuario.Departamento;
import lat.redu.usuario.Rol;
import lat.redu.usuario.Usuario;

public record PerfilVista(Long id, String email, String username, String descripcion, String fotoUrl,
                          Rol rol, Carrera carrera, Departamento departamento) {
    static PerfilVista de(Usuario u) {
        return new PerfilVista(u.getId(), u.getEmail(), u.getUsername(), u.getDescripcion(), u.getFotoUrl(),
                u.getRol(), u.getCarrera(), u.getDepartamento());
    }
}
