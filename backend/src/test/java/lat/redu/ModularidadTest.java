package lat.redu;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

class ModularidadTest {
    private final ApplicationModules modulos = ApplicationModules.of(ReduApplication.class);

    /** Falla si un módulo usa clases internas de otro o si aparece un ciclo. */
    @Test
    void losModulosRespetanSusLimites() {
        modulos.verify();
    }

    @Test
    void generaDiagramas() {
        new Documenter(modulos).writeModulesAsPlantUml();
    }
}
