package lat.redu.usuario.internal;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * @param dominios              dominios de correo admitidos; vacío admite cualquiera
 * @param puntoDistingueAlumnos en UTEC los alumnos usan nombre.apellido@ y los profesores no llevan punto
 */
@ConfigurationProperties("redu.registro")
public record PropiedadesRegistro(@DefaultValue("utec.edu.pe") List<String> dominios,
                                  @DefaultValue("true") boolean puntoDistingueAlumnos) {
}
