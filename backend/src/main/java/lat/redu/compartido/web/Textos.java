package lat.redu.compartido.web;

import java.util.Locale;

public final class Textos {
    private Textos() {}

    /** Patrón LIKE en minúsculas con los comodines del usuario escapados con '!'. */
    public static String patron(String busqueda) {
        if (busqueda == null || busqueda.isBlank()) return "%";
        String limpio = busqueda.strip().toLowerCase(Locale.ROOT)
                .replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return "%" + limpio + "%";
    }
}
