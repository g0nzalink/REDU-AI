package lat.redu.compartido.config;

import org.hibernate.boot.model.FunctionContributions;
import org.hibernate.boot.model.FunctionContributor;
import org.hibernate.type.StandardBasicTypes;

/** Enseña a Hibernate las funciones propias de la base, para poder usarlas en consultas JPQL. */
public class FuncionesSql implements FunctionContributor {
    @Override
    public void contributeFunctions(FunctionContributions contribuciones) {
        contribuciones.getFunctionRegistry()
                .namedDescriptorBuilder("sin_tildes")
                .setExactArgumentCount(1)
                .setInvariantType(contribuciones.getTypeConfiguration()
                        .getBasicTypeRegistry().resolve(StandardBasicTypes.STRING))
                .register();
    }
}
