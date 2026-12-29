package lat.redu.publicacion.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import lat.redu.publicacion.Etiqueta;
import lat.redu.publicacion.internal.EstadoProyecto;

final class Peticiones {
    private Peticiones() {}

    record DatosEvento(
            Long clubId,
            @NotBlank(message = "Escribe un título.") @Size(max = 120, message = "Usa 120 caracteres como máximo.") String titulo,
            @Size(max = 5000, message = "Usa 5000 caracteres como máximo.") String descripcion,
            @NotEmpty(message = "Elige al menos una etiqueta.") @Size(max = 8, message = "Elige 8 etiquetas como máximo.") Set<@NotNull Etiqueta> etiquetas,
            @NotNull(message = "Elige la fecha y la hora.") LocalDateTime fecha,
            @NotBlank(message = "Indica el lugar.") @Size(max = 160, message = "Usa 160 caracteres como máximo.") String lugar) {}

    record DatosProyecto(
            @NotBlank(message = "Escribe un título.") @Size(max = 120, message = "Usa 120 caracteres como máximo.") String titulo,
            @Size(max = 5000, message = "Usa 5000 caracteres como máximo.") String descripcion,
            @NotEmpty(message = "Elige al menos una etiqueta.") @Size(max = 8, message = "Elige 8 etiquetas como máximo.") Set<@NotNull Etiqueta> etiquetas,
            @NotNull(message = "Indica cuántas personas buscas.") @Min(value = 1, message = "Busca al menos a una persona.") @Max(value = 500, message = "El máximo es 500.") Integer capacidad,
            EstadoProyecto estado,
            LocalDate cierre) {}

    record NuevoComentario(
            @NotBlank(message = "Escribe un comentario.") @Size(max = 1000, message = "Usa 1000 caracteres como máximo.") String contenido) {}
}
