package um.edu.ar.catalogo_programacion2.application.integration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class CatalogSnapshotSynchronizationCoordinator {

    private static final Logger LOGGER =
        LoggerFactory.getLogger(CatalogSnapshotSynchronizationCoordinator.class);

    private final SynchronizeCatalogSnapshotUseCase synchronizeSnapshot;
    private final CatalogIncrementalStore catalogStore;
    private final AtomicBoolean synchronizationInProgress = new AtomicBoolean();
    private final AtomicReference<SnapshotAttempt> lastAttempt = new AtomicReference<>(SnapshotAttempt.notRun());

    public CatalogSnapshotSynchronizationCoordinator(
        SynchronizeCatalogSnapshotUseCase synchronizeSnapshot,
        CatalogIncrementalStore catalogStore
    ) {
        this.synchronizeSnapshot = synchronizeSnapshot;
        this.catalogStore = catalogStore;
    }

    public SnapshotSynchronizationStatus status() {
        SnapshotAttempt attempt = lastAttempt.get();
        return new SnapshotSynchronizationStatus(
            attempt.state(),
            catalogStore.currentVersion(),
            attempt.startedAt(),
            attempt.completedAt(),
            attempt.snapshotVersion(),
            attempt.error()
        );
    }

    public SnapshotSynchronizationStatus initializeIfEmpty() {
        if (catalogStore.currentVersion() > 0) {
            return status();
        }
        return synchronize();
    }

    public SnapshotSynchronizationStatus synchronize() {
        if (!synchronizationInProgress.compareAndSet(false, true)) {
            throw new SnapshotSynchronizationInProgressException();
        }

        Instant startedAt = Instant.now();
        lastAttempt.set(new SnapshotAttempt("RUNNING", startedAt, null, null, null));
        try {
            long snapshotVersion = synchronizeSnapshot.synchronize();
            lastAttempt.set(new SnapshotAttempt("SUCCEEDED", startedAt, Instant.now(), snapshotVersion, null));
            LOGGER.info("Catalog snapshot synchronization completed at version {}.", snapshotVersion);
        } catch (RuntimeException exception) {
            lastAttempt.set(new SnapshotAttempt(
                "FAILED",
                startedAt,
                Instant.now(),
                null,
                "Snapshot synchronization failed. Check catalog service logs."
            ));
            LOGGER.error("Catalog snapshot synchronization failed.", exception);
        } finally {
            synchronizationInProgress.set(false);
        }
        return status();
    }

    private record SnapshotAttempt(
        String state,
        Instant startedAt,
        Instant completedAt,
        Long snapshotVersion,
        String error
    ) {
        private static SnapshotAttempt notRun() {
            return new SnapshotAttempt("NOT_RUN", null, null, null, null);
        }
    }
}
