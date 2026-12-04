package um.edu.ar.catalogo_programacion2.application.integration;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CatalogSnapshotSynchronizationCoordinatorTests {

    @Test
    void synchronizesAutomaticallyWhenLocalCatalogIsEmpty() {
        CatalogIncrementalStore catalogStore = mock(CatalogIncrementalStore.class);
        SynchronizeCatalogSnapshotUseCase synchronizeSnapshot = mock(SynchronizeCatalogSnapshotUseCase.class);
        when(catalogStore.currentVersion()).thenReturn(0L, 7L);
        when(synchronizeSnapshot.synchronize()).thenReturn(7L);
        CatalogSnapshotSynchronizationCoordinator coordinator =
            new CatalogSnapshotSynchronizationCoordinator(synchronizeSnapshot, catalogStore);

        SnapshotSynchronizationStatus status = coordinator.initializeIfEmpty();

        assertThat(status.state()).isEqualTo("SUCCEEDED");
        assertThat(status.currentCatalogVersion()).isEqualTo(7L);
        assertThat(status.snapshotVersion()).isEqualTo(7L);
        assertThat(status.startedAt()).isNotNull();
        assertThat(status.completedAt()).isNotNull();
        verify(synchronizeSnapshot).synchronize();
    }

    @Test
    void doesNotFetchSnapshotWhenLocalCatalogAlreadyHasData() {
        CatalogIncrementalStore catalogStore = mock(CatalogIncrementalStore.class);
        SynchronizeCatalogSnapshotUseCase synchronizeSnapshot = mock(SynchronizeCatalogSnapshotUseCase.class);
        when(catalogStore.currentVersion()).thenReturn(729L);
        CatalogSnapshotSynchronizationCoordinator coordinator =
            new CatalogSnapshotSynchronizationCoordinator(synchronizeSnapshot, catalogStore);

        SnapshotSynchronizationStatus status = coordinator.initializeIfEmpty();

        assertThat(status.state()).isEqualTo("NOT_RUN");
        assertThat(status.currentCatalogVersion()).isEqualTo(729L);
        verify(synchronizeSnapshot, never()).synchronize();
    }

    @Test
    void exposesFailedSnapshotAttemptWithoutLeakingExceptionDetails() {
        CatalogIncrementalStore catalogStore = mock(CatalogIncrementalStore.class);
        SynchronizeCatalogSnapshotUseCase synchronizeSnapshot = mock(SynchronizeCatalogSnapshotUseCase.class);
        when(catalogStore.currentVersion()).thenReturn(0L);
        when(synchronizeSnapshot.synchronize()).thenThrow(new IllegalStateException("private upstream response"));
        CatalogSnapshotSynchronizationCoordinator coordinator =
            new CatalogSnapshotSynchronizationCoordinator(synchronizeSnapshot, catalogStore);

        SnapshotSynchronizationStatus status = coordinator.synchronize();

        assertThat(status.state()).isEqualTo("FAILED");
        assertThat(status.currentCatalogVersion()).isZero();
        assertThat(status.error()).contains("Check catalog service logs.")
            .doesNotContain("private upstream response");
        assertThat(status.completedAt()).isNotNull();
    }
}
