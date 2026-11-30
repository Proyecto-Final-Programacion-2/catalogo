package um.edu.ar.catalogo_programacion2.application.integration;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CatalogSnapshotSyncServiceTests {

    @Test
    void fetchesSnapshotThenReplacesLocalCopyAndReturnsVersion() {
        CatedraCatalogPort remote = mock(CatedraCatalogPort.class);
        CatalogSnapshotStore local = mock(CatalogSnapshotStore.class);
        CatedraSnapshot snapshot = new CatedraSnapshot(7, Instant.parse("2026-09-10T13:44:59Z"),
            List.of(), List.of(), List.of());
        when(remote.fetchSnapshot()).thenReturn(snapshot);

        long version = new CatalogSnapshotSyncService(remote, local).synchronize();

        assertThat(version).isEqualTo(7);
        verify(local).replaceSnapshot(snapshot);
    }

    @Test
    void doesNotReplaceLocalCopyWhenRemoteSnapshotCannotBeFetched() {
        CatedraCatalogPort remote = mock(CatedraCatalogPort.class);
        CatalogSnapshotStore local = mock(CatalogSnapshotStore.class);
        when(remote.fetchSnapshot()).thenThrow(new IllegalStateException("remote unavailable"));

        assertThatThrownBy(() -> new CatalogSnapshotSyncService(remote, local).synchronize())
            .isInstanceOf(IllegalStateException.class)
            .hasMessage("remote unavailable");
        verify(local, never()).replaceSnapshot(org.mockito.ArgumentMatchers.any());
    }
}
