package lat.redu.publicacion.internal;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import lat.redu.compartido.web.Textos;
import lat.redu.compartido.web.UsuarioActual;
import lat.redu.publicacion.Etiqueta;
import org.springframework.data.jpa.domain.Specification;

/** Criterios de búsqueda; los que valen null no se aplican. */
public record Filtros(Tipo tipo, String q, Etiqueta etiqueta, Long autorId, Long clubId,
                      EstadoProyecto estado, Cuando cuando, Revision revision) {

    public enum Tipo { EVENTO, PROYECTO }

    public enum Cuando { PROXIMOS, PASADOS }

    Specification<Publicacion> comoConsulta(LocalDateTime ahora, UsuarioActual quien) {
        return (raiz, consulta, cb) -> {
            List<Predicate> y = new ArrayList<>();
            LocalDate hoy = ahora.toLocalDate();
            if (tipo != null) {
                y.add(cb.equal(raiz.type(), cb.literal(tipo == Tipo.EVENTO ? Evento.class : Proyecto.class)));
            }
            if (q != null && !q.isBlank()) {
                var patron = plano(cb, cb.literal(Textos.patron(q)));
                y.add(cb.or(
                        cb.like(plano(cb, raiz.get("titulo")), patron, '!'),
                        cb.like(plano(cb, raiz.get("descripcion")), patron, '!'),
                        cb.like(plano(cb, raiz.join("autor").get("username")), patron, '!')));
            }
            if (etiqueta != null) y.add(cb.isMember(etiqueta, raiz.get("etiquetas")));
            if (autorId != null) y.add(cb.equal(raiz.get("autor").get("id"), autorId));
            if (clubId != null) y.add(cb.equal(cb.treat(raiz, Evento.class).join("club", JoinType.LEFT).get("id"), clubId));
            if (cuando != null) {
                Expression<LocalDateTime> fecha = cb.treat(raiz, Evento.class).get("fecha");
                y.add(cuando == Cuando.PROXIMOS ? cb.greaterThanOrEqualTo(fecha, ahora) : cb.lessThan(fecha, ahora));
            }
            if (estado != null) {
                var proyecto = cb.treat(raiz, Proyecto.class);
                Expression<LocalDate> cierre = proyecto.get("cierre");
                var guardado = cb.equal(proyecto.get("estado"), estado);
                y.add(estado == EstadoProyecto.CERRADO
                        ? cb.or(guardado, cb.lessThan(cierre, hoy))
                        : cb.and(guardado, cb.or(cb.isNull(cierre), cb.greaterThanOrEqualTo(cierre, hoy))));
            }
            y.add(visible(raiz, cb, quien));
            // Una agenda se lee por fecha del evento; el resto conserva el orden de la página pedida.
            if (cuando != null && consulta.getResultType() != Long.class) {
                var fecha = cb.treat(raiz, Evento.class).get("fecha");
                consulta.orderBy(cuando == Cuando.PROXIMOS ? cb.asc(fecha) : cb.desc(fecha), cb.desc(raiz.get("id")));
            }
            return cb.and(y.toArray(Predicate[]::new));
        };
    }

    /** Los listados muestran lo aprobado. Lo demás hay que pedirlo: el autor lo suyo y la administración todo. */
    private Predicate visible(Root<Publicacion> raiz, CriteriaBuilder cb, UsuarioActual quien) {
        Expression<Revision> valor = cb.treat(raiz, Proyecto.class).get("revision");
        boolean mias = quien.id().equals(autorId);
        if (revision != null) {
            var pedida = cb.equal(valor, revision);
            return quien.esAdmin() || mias || revision == Revision.APROBADO ? pedida
                    : cb.and(pedida, cb.equal(raiz.get("autor").get("id"), quien.id()));
        }
        return mias ? cb.conjunction()
                : cb.or(cb.equal(raiz.type(), cb.literal(Evento.class)), cb.equal(valor, Revision.APROBADO));
    }

    private static Expression<String> plano(CriteriaBuilder cb, Expression<String> texto) {
        return cb.function("sin_tildes", String.class, texto);
    }
}
