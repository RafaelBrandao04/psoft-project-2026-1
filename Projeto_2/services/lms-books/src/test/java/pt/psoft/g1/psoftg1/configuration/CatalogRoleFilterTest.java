package pt.psoft.g1.psoftg1.configuration;

import org.junit.jupiter.api.Test;
import org.springframework.core.type.classreading.MetadataReader;
import org.springframework.core.type.classreading.SimpleMetadataReaderFactory;
import org.springframework.mock.env.MockEnvironment;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;

class CatalogRoleFilterTest {

    private final SimpleMetadataReaderFactory readers = new SimpleMetadataReaderFactory();

    @Test
    void theCommandRoleLeavesOnlyTheReadModelOut() throws IOException {
        CatalogRoleFilter filter = filter();
        assertThat(excluded(filter, "pt.psoft.g1.psoftg1.catalogquery.projection.CatalogProjection")).isTrue();
        assertThat(excluded(filter, "pt.psoft.g1.psoftg1.bookmanagement.services.BookServiceImpl")).isFalse();
        assertThat(excluded(filter, "pt.psoft.g1.psoftg1.shared.outbox.OutboxRelay")).isFalse();
        assertThat(excluded(filter, SecurityConfig.class.getName())).isFalse();
    }

    @Test
    void theQueryRoleKeepsTheReadModelAndWhatBothRolesNeed() throws IOException {
        CatalogRoleFilter filter = filter("query");
        assertThat(excluded(filter, "pt.psoft.g1.psoftg1.catalogquery.projection.CatalogProjection")).isFalse();
        assertThat(excluded(filter, SecurityConfig.class.getName())).isFalse();
        assertThat(excluded(filter, ApiConfig.class.getName())).isFalse();
        assertThat(excluded(filter, RabbitmqConfig.class.getName())).isFalse();
        assertThat(excluded(filter, RabbitmqProperties.class.getName())).isFalse();
        assertThat(excluded(filter, "pt.psoft.g1.psoftg1.shared.outbox.DomainEventParser")).isFalse();
        assertThat(excluded(filter, "pt.psoft.g1.psoftg1.exceptions.GlobalExceptionHandler")).isFalse();
        // nothing of the command side: no JPA, no Outbox, no Sagas
        assertThat(excluded(filter, "pt.psoft.g1.psoftg1.bookmanagement.services.BookServiceImpl")).isTrue();
        assertThat(excluded(filter, "pt.psoft.g1.psoftg1.shared.outbox.OutboxRelay")).isTrue();
        assertThat(excluded(filter, JpaConfig.class.getName())).isTrue();
        assertThat(excluded(filter, CommandMessagingConfig.class.getName())).isTrue();
    }

    private static CatalogRoleFilter filter(String... profiles) {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles(profiles);
        CatalogRoleFilter filter = new CatalogRoleFilter();
        filter.setEnvironment(environment);
        return filter;
    }

    private boolean excluded(CatalogRoleFilter filter, String className) throws IOException {
        MetadataReader reader = readers.getMetadataReader(className);
        return filter.match(reader, readers);
    }
}
