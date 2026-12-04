package um.edu.ar.catalogo_programacion2.infrastructure.integration.catedra;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import um.edu.ar.catalogo_programacion2.application.integration.CatalogSnapshotSynchronizationCoordinator;

@Component
public class CatalogSnapshotStartupInitializer implements ApplicationRunner {

    private final CatalogSnapshotSynchronizationCoordinator synchronizationCoordinator;

    public CatalogSnapshotStartupInitializer(
        CatalogSnapshotSynchronizationCoordinator synchronizationCoordinator
    ) {
        this.synchronizationCoordinator = synchronizationCoordinator;
    }

    @Override
    public void run(ApplicationArguments args) {
        synchronizationCoordinator.initializeIfEmpty();
    }
}
