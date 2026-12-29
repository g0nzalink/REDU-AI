package lat.redu.tiemporeal;

/** Evento de aplicación: se entrega al usuario cuando la transacción que lo publicó se confirma. */
public record AvisoTiempoReal(Long usuarioId, Tipo tipo, Object datos) {
    public enum Tipo { NOTIFICACION, MENSAJE }
}
