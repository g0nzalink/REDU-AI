package lat.redu.club;

/** Se publica dentro de la transacción, antes de borrar el club, para que otros módulos limpien lo suyo. */
public record ClubEliminado(Long clubId) {
}
