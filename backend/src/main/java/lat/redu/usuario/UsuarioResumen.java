package lat.redu.usuario;

/** Lo mínimo para mostrar a una persona en cualquier pantalla. */
public record UsuarioResumen(Long id, String username, String fotoUrl) {
    public static UsuarioResumen de(Usuario u) {
        return new UsuarioResumen(u.getId(), u.getUsername(), u.getFotoUrl());
    }
}
