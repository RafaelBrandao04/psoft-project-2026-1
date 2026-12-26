package pt.psoft.g1.psoftg1.configuration;

import org.springframework.context.EnvironmentAware;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.core.type.classreading.MetadataReader;
import org.springframework.core.type.classreading.MetadataReaderFactory;
import org.springframework.core.type.filter.TypeFilter;

import java.util.Set;

/**
 * One artifact, two roles (CQRS, ADD TM-01). With the {@code query} profile only the read model
 * ({@code catalogquery}) and the classes both roles need are scanned; without it, everything except the read model
 * (command side: PostgreSQL, Outbox, Sagas, RF3). It is an exclusion filter of the main component scan, so the
 * filters of the Spring Boot test slices keep working.
 */
public class CatalogRoleFilter implements TypeFilter, EnvironmentAware {

    static final String QUERY_PROFILE = "query";
    private static final String QUERY_PACKAGE = "pt.psoft.g1.psoftg1.catalogquery.";
    private static final String EXCEPTIONS_PACKAGE = "pt.psoft.g1.psoftg1.exceptions.";

    /** Needed by both roles: security (same JWT as every service), REST and error handling, broker topology. */
    private static final Set<String> SHARED = Set.of(
            SecurityConfig.class.getName(),
            ApiConfig.class.getName(),
            RabbitmqProperties.class.getName(),
            RabbitmqConfig.class.getName(),
            "pt.psoft.g1.psoftg1.shared.outbox.DomainEventParser");

    private boolean queryRole;

    @Override
    public void setEnvironment(Environment environment) {
        queryRole = environment.acceptsProfiles(Profiles.of(QUERY_PROFILE));
    }

    /** Returns true for the classes to leave out of this role. */
    @Override
    public boolean match(MetadataReader reader, MetadataReaderFactory factory) {
        String className = reader.getClassMetadata().getClassName();
        boolean readModel = className.startsWith(QUERY_PACKAGE);
        if (!queryRole) {
            return readModel;
        }
        return !(readModel || SHARED.contains(className) || className.startsWith(EXCEPTIONS_PACKAGE));
    }
}
