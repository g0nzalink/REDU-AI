package lat.redu.compartido.web;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/** Respuesta paginada con un contrato propio, independiente de Spring Data. */
public record Pagina<T>(List<T> contenido, int pagina, int tamano, long total, boolean hayMas) {

    private static final int TAMANO_MAXIMO = 50;

    public static <E, T> Pagina<T> de(Page<E> page, Function<E, T> mapear) {
        return de(page, page.getContent().stream().map(mapear).toList());
    }

    public static <T> Pagina<T> de(Page<?> page, List<T> contenido) {
        return new Pagina<>(contenido, page.getNumber(), page.getSize(), page.getTotalElements(), page.hasNext());
    }

    /** Normaliza los parámetros que llegan del cliente para que nadie pida páginas gigantes. */
    public static Pageable pedir(int pagina, int tamano, Sort orden) {
        return PageRequest.of(Math.max(pagina, 0), Math.clamp(tamano, 1, TAMANO_MAXIMO), orden);
    }
}
