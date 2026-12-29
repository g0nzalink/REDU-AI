package lat.redu.club;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lat.redu.usuario.Usuario;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "clubes")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Club {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String email;
    private String nombre;
    private String descripcion;
    private String logoUrl;

    public Club(String email, String nombre, String descripcion) {
        this.email = Usuario.normalizarEmail(email);
        this.nombre = nombre.strip();
        this.descripcion = descripcion == null ? "" : descripcion.strip();
    }

    public void cambiarLogo(String url) {
        this.logoUrl = url;
    }
}
