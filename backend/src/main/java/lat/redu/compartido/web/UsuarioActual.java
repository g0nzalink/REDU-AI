package lat.redu.compartido.web;

/** Quién hace la petición. Se inyecta como parámetro en los controladores a partir del JWT. */
public record UsuarioActual(Long id, boolean esAdmin) {
}
