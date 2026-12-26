package pt.psoft.g1.psoftg1.shared.events;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * The Bootstrapper writes the initial catalogue straight into the repositories, without events. Right after it, the
 * whole catalogue is republished, so the query side starts with the same data.
 */
@Component
@Profile("bootstrap & !test")
@Order(10)
@RequiredArgsConstructor
public class CatalogSnapshotOnBootstrap implements CommandLineRunner {

    private final CatalogSnapshotService snapshotService;

    @Override
    public void run(String... args) {
        snapshotService.republishAll();
    }
}
