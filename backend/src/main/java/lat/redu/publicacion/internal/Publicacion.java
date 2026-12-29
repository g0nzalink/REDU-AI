package lat.redu.publicacion.internal;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import lat.redu.publicacion.Etiqueta;
import lat.redu.usuario.Usuario;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;

/** Lo común a eventos y proyectos. */
@Entity
@Table(name = "publicaciones")
@Inheritance(strategy = InheritanceType.JOINED)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class Publicacion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "autor_id")
    private Usuario autor;
    private String titulo;
    private String descripcion;
    private String imagenUrl;
    private Instant publicadaEn;
    private Instant modificadaEn;
    @ElementCollection
    @CollectionTable(name = "publicacion_etiquetas", joinColumns = @JoinColumn(name = "publicacion_id"))
    @Column(name = "etiqueta")
    @Enumerated(EnumType.STRING)
    @OrderBy
    @BatchSize(size = 50)
    private Set<Etiqueta> etiquetas = new LinkedHashSet<>();

    protected Publicacion(Usuario autor, String titulo, String descripcion, Collection<Etiqueta> etiquetas) {
        this.autor = autor;
        this.publicadaEn = Instant.now();
        escribir(titulo, descripcion, etiquetas);
    }

    protected void editar(String titulo, String descripcion, Collection<Etiqueta> etiquetas) {
        escribir(titulo, descripcion, etiquetas);
        this.modificadaEn = Instant.now();
    }

    private void escribir(String titulo, String descripcion, Collection<Etiqueta> etiquetas) {
        this.titulo = titulo.strip();
        this.descripcion = descripcion == null ? "" : descripcion.strip();
        this.etiquetas.retainAll(etiquetas);
        this.etiquetas.addAll(etiquetas);
    }

    public void cambiarImagen(String url) {
        this.imagenUrl = url;
    }

    protected void publicarAhora() {
        this.publicadaEn = Instant.now();
    }

    /** Lo que todavía no es público solo lo ven su autor y la administración. */
    public boolean esPublica() {
        return true;
    }

    public boolean esDe(Long usuarioId) {
        return autor.getId().equals(usuarioId);
    }
}
