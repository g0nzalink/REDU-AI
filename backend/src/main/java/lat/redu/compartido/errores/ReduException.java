package lat.redu.compartido.errores;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Error de negocio con un estado HTTP y un mensaje que se puede mostrar al usuario. */
@Getter
public class ReduException extends RuntimeException {
    private final HttpStatus estado;

    private ReduException(HttpStatus estado, String mensaje) {
        super(mensaje);
        this.estado = estado;
    }

    public static ReduException noEncontrado(String mensaje) {
        return new ReduException(HttpStatus.NOT_FOUND, mensaje);
    }

    public static ReduException conflicto(String mensaje) {
        return new ReduException(HttpStatus.CONFLICT, mensaje);
    }

    public static ReduException prohibido(String mensaje) {
        return new ReduException(HttpStatus.FORBIDDEN, mensaje);
    }

    public static ReduException invalido(String mensaje) {
        return new ReduException(HttpStatus.BAD_REQUEST, mensaje);
    }

    public static ReduException noAutenticado(String mensaje) {
        return new ReduException(HttpStatus.UNAUTHORIZED, mensaje);
    }
}
