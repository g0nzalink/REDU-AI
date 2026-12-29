package lat.redu.demo;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Cuentas ficticias para entrar con un clic en una instalación de prueba. Lista vacía si la demo está apagada. */
@RestController
class DemoController {
    @Value("${redu.demo:false}")
    private boolean activa;

    record CuentaDemo(String email, String contrasena, String nombre, String detalle) {}

    @GetMapping("/api/v1/auth/demo")
    List<CuentaDemo> cuentas() {
        if (!activa) return List.of();
        return List.of(
                new CuentaDemo("ana.torres@utec.edu.pe", DatosDemo.CONTRASENA, "Ana Torres", "Alumna y directiva del CPC"),
                new CuentaDemo("diego.paz@utec.edu.pe", DatosDemo.CONTRASENA, "Diego Paz", "Alumno"),
                new CuentaDemo("mquispe@utec.edu.pe", DatosDemo.CONTRASENA, "Marco Quispe", "Profesor"));
    }
}
