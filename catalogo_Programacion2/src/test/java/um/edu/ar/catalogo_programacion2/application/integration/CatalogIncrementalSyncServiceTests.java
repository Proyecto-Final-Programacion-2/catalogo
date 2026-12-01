package um.edu.ar.catalogo_programacion2.application.integration;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CatalogIncrementalSyncServiceTests {

    private static final Instant PUBLISHED_AT = Instant.parse("2026-09-10T13:44:59Z");

    @Test
    void appliesAllMissingVersionsInOrderInOneStoreOperation() {
        CatedraSyncReadPort remote = mock(CatedraSyncReadPort.class);
        CatalogIncrementalStore local = mock(CatalogIncrementalStore.class);
        CatedraCatalogPort rest = mock(CatedraCatalogPort.class);
        CatalogUpdatedEvent event = event(2);
        when(local.isEventProcessed(event.eventId())).thenReturn(false);
        when(local.currentVersion()).thenReturn(0L);
        when(remote.readMetadata()).thenReturn(new CatalogSyncMetadata(2, 0, PUBLISHED_AT));
        when(remote.readChanges(1)).thenReturn(changes(1));
        when(remote.readChanges(2)).thenReturn(changes(2));
        when(remote.readChangedEntities(changes(1))).thenReturn(emptyEntities());
        when(remote.readChangedEntities(changes(2))).thenReturn(emptyEntities());

        new CatalogIncrementalSyncService(remote, local, rest).process(event);

        verify(local).applyIncremental(eq(event), eq(0L), eq(2L), eq(PUBLISHED_AT),
            argThat(batch -> batch.size() == 2
                && batch.get(0).version() == 1
                && batch.get(1).version() == 2));
    }

    @Test
    void ignoresDuplicateEventWithoutReadingRedisOrWritingAgain() {
        CatedraSyncReadPort remote = mock(CatedraSyncReadPort.class);
        CatalogIncrementalStore local = mock(CatalogIncrementalStore.class);
        CatedraCatalogPort rest = mock(CatedraCatalogPort.class);
        CatalogUpdatedEvent event = event(2);
        when(local.isEventProcessed(event.eventId())).thenReturn(true);

        new CatalogIncrementalSyncService(remote, local, rest).process(event);

        verifyNoInteractions(remote);
        verify(local, never()).currentVersion();
        verify(local, never()).applyIncremental(
            org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.anyLong(),
            org.mockito.ArgumentMatchers.anyLong(),
            org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.anyList()
        );
    }

    @Test
    void replacesLocalCopyWithSnapshotWhenRedisHistoryNoLongerCoversLocalVersion() {
        CatedraSyncReadPort remote = mock(CatedraSyncReadPort.class);
        CatalogIncrementalStore local = mock(CatalogIncrementalStore.class);
        CatedraCatalogPort rest = mock(CatedraCatalogPort.class);
        CatalogUpdatedEvent event = event(2);
        CatedraSnapshot snapshot = snapshot(2);
        when(local.isEventProcessed(event.eventId())).thenReturn(false);
        when(local.currentVersion()).thenReturn(0L);
        when(remote.readMetadata()).thenReturn(new CatalogSyncMetadata(2, 1, PUBLISHED_AT));
        when(rest.fetchSnapshot()).thenReturn(snapshot);

        new CatalogIncrementalSyncService(remote, local, rest).process(event);

        verify(rest).fetchSnapshot();
        verify(local).replaceWithSnapshotAndRecordEvent(snapshot, event);
        verify(local, never()).applyIncremental(
            org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.anyLong(),
            org.mockito.ArgumentMatchers.anyLong(),
            org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.anyList()
        );
    }

    @Test
    void leavesEventUnprocessedWhenFetchedSnapshotIsOlderThanEvent() {
        CatedraSyncReadPort remote = mock(CatedraSyncReadPort.class);
        CatalogIncrementalStore local = mock(CatalogIncrementalStore.class);
        CatedraCatalogPort rest = mock(CatedraCatalogPort.class);
        CatalogUpdatedEvent event = event(2);
        when(local.isEventProcessed(event.eventId())).thenReturn(false);
        when(local.currentVersion()).thenReturn(0L);
        when(remote.readMetadata()).thenReturn(new CatalogSyncMetadata(2, 1, PUBLISHED_AT));
        when(rest.fetchSnapshot()).thenReturn(snapshot(1));

        assertThatThrownBy(() ->
            new CatalogIncrementalSyncService(remote, local, rest).process(event))
            .isInstanceOf(CatalogHistoryUnavailableException.class)
            .hasMessageContaining("older than the Kafka event");
        verify(local, never()).replaceWithSnapshotAndRecordEvent(
            org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.any()
        );
    }

    @Test
    void fallsBackToSnapshotWhenRedisChangeRecordIsMissing() {
        CatedraSyncReadPort remote = mock(CatedraSyncReadPort.class);
        CatalogIncrementalStore local = mock(CatalogIncrementalStore.class);
        CatedraCatalogPort rest = mock(CatedraCatalogPort.class);
        CatalogUpdatedEvent event = event(2);
        CatedraSnapshot snapshot = snapshot(2);
        when(local.isEventProcessed(event.eventId())).thenReturn(false);
        when(local.currentVersion()).thenReturn(0L);
        when(remote.readMetadata()).thenReturn(new CatalogSyncMetadata(2, 0, PUBLISHED_AT));
        when(remote.readChanges(1)).thenThrow(new CatalogHistoryUnavailableException("missing changes"));
        when(rest.fetchSnapshot()).thenReturn(snapshot);

        new CatalogIncrementalSyncService(remote, local, rest).process(event);

        verify(local).replaceWithSnapshotAndRecordEvent(snapshot, event);
    }

    @Test
    void staleNotificationIsRecordedWithoutRedisReadsOrCatalogMutation() {
        CatedraSyncReadPort remote = mock(CatedraSyncReadPort.class);
        CatalogIncrementalStore local = mock(CatalogIncrementalStore.class);
        CatedraCatalogPort rest = mock(CatedraCatalogPort.class);
        CatalogUpdatedEvent event = event(2);
        when(local.isEventProcessed(event.eventId())).thenReturn(false);
        when(local.currentVersion()).thenReturn(2L);

        new CatalogIncrementalSyncService(remote, local, rest).process(event);

        verify(local).recordProcessedEvent(event);
        verifyNoInteractions(remote);
        verify(local, never()).applyIncremental(
            org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.anyLong(),
            org.mockito.ArgumentMatchers.anyLong(),
            org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.anyList()
        );
        verify(local, never()).replaceWithSnapshotAndRecordEvent(
            org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.any()
        );
    }

    private CatalogUpdatedEvent event(long version) {
        return new CatalogUpdatedEvent(
            "event-" + version,
            "CatalogUpdated",
            version,
            PUBLISHED_AT,
            "catedra",
            1
        );
    }

    private CatalogChanges changes(long version) {
        return new CatalogChanges(version, Set.of(), Set.of(), Set.of());
    }

    private ChangedCatalogEntities emptyEntities() {
        return new ChangedCatalogEntities(Map.of(), Map.of(), Map.of());
    }

    private CatedraSnapshot snapshot(long version) {
        return new CatedraSnapshot(version, PUBLISHED_AT, java.util.List.of(), java.util.List.of(), java.util.List.of());
    }
}
