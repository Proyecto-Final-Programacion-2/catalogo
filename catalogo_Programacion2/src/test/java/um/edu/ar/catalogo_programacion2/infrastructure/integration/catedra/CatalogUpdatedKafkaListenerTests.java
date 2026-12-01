package um.edu.ar.catalogo_programacion2.infrastructure.integration.catedra;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.support.Acknowledgment;
import um.edu.ar.catalogo_programacion2.application.integration.CatalogIncrementalSyncService;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class CatalogUpdatedKafkaListenerTests {

    private final CatalogIncrementalSyncService syncService = mock(CatalogIncrementalSyncService.class);
    private final Acknowledgment acknowledgment = mock(Acknowledgment.class);
    private final CatalogUpdatedKafkaListener listener =
        new CatalogUpdatedKafkaListener(new ObjectMapper().findAndRegisterModules(), syncService);

    @Test
    void processesValidEventAndAcknowledgesOnlyAfterServiceReturns() {
        ConsumerRecord<String, String> record = record("7", """
            {
              "eventId": "event-7",
              "eventType": "CatalogUpdated",
              "newVersion": 7,
              "occurredAt": "2026-09-10T13:44:59Z",
              "source": "catedra",
              "schemaVersion": 1
            }
            """);

        listener.onCatalogUpdated(record, acknowledgment);

        verify(syncService).process(org.mockito.ArgumentMatchers.argThat(event ->
            event.eventId().equals("event-7") && event.newVersion() == 7));
        verify(acknowledgment).acknowledge();
    }

    @Test
    void rejectsMismatchedMessageKeyWithoutAcknowledging() {
        ConsumerRecord<String, String> record = record("8", """
            {
              "eventId": "event-7",
              "eventType": "CatalogUpdated",
              "newVersion": 7,
              "occurredAt": "2026-09-10T13:44:59Z",
              "source": "catedra",
              "schemaVersion": 1
            }
            """);

        assertThatThrownBy(() -> listener.onCatalogUpdated(record, acknowledgment))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("key");

        verify(syncService, never()).process(org.mockito.ArgumentMatchers.any());
        verify(acknowledgment, never()).acknowledge();
    }

    @Test
    void rejectsUnsupportedSchemaWithoutAcknowledging() {
        ConsumerRecord<String, String> record = record("7", """
            {
              "eventId": "event-7",
              "eventType": "CatalogUpdated",
              "newVersion": 7,
              "occurredAt": "2026-09-10T13:44:59Z",
              "source": "catedra",
              "schemaVersion": 2
            }
            """);

        assertThatThrownBy(() -> listener.onCatalogUpdated(record, acknowledgment))
            .isInstanceOf(IllegalArgumentException.class);

        verify(acknowledgment, never()).acknowledge();
    }

    @Test
    void doesNotAcknowledgeWhenIncrementalOrSnapshotPersistenceThrows() {
        ConsumerRecord<String, String> record = record("7", """
            {
              "eventId": "event-7",
              "eventType": "CatalogUpdated",
              "newVersion": 7,
              "occurredAt": "2026-09-10T13:44:59Z",
              "source": "catedra",
              "schemaVersion": 1
            }
            """);
        doThrow(new IllegalStateException("persistence failed"))
            .when(syncService)
            .process(org.mockito.ArgumentMatchers.any());

        assertThatThrownBy(() -> listener.onCatalogUpdated(record, acknowledgment))
            .isInstanceOf(IllegalStateException.class)
            .hasMessage("persistence failed");

        verify(acknowledgment, never()).acknowledge();
    }

    private ConsumerRecord<String, String> record(String key, String payload) {
        return new ConsumerRecord<>("catalog-topic", 0, 0, key, payload);
    }
}
