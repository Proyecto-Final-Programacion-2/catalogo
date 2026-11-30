package um.edu.ar.catalogo_programacion2.infrastructure.integration.catedra;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import um.edu.ar.catalogo_programacion2.application.integration.CatalogIncrementalSyncService;
import um.edu.ar.catalogo_programacion2.application.integration.CatalogUpdatedEvent;

@Component
@ConditionalOnExpression(
    "'${app.catedra.kafka.bootstrap-servers:}' != '' "
        + "and '${app.catedra.kafka.consumer-group-id:}' != '' "
        + "and '${app.catedra.kafka.catalog-topic:}' != '' "
        + "and '${app.catedra.redis.host:}' != ''"
)
public class CatalogUpdatedKafkaListener {

    private final ObjectMapper objectMapper;
    private final CatalogIncrementalSyncService incrementalSyncService;

    public CatalogUpdatedKafkaListener(
        ObjectMapper objectMapper,
        CatalogIncrementalSyncService incrementalSyncService
    ) {
        this.objectMapper = objectMapper;
        this.incrementalSyncService = incrementalSyncService;
    }

    @KafkaListener(
        topics = "${app.catedra.kafka.catalog-topic}",
        groupId = "${app.catedra.kafka.consumer-group-id}",
        containerFactory = "catedraCatalogListenerContainerFactory"
    )
    public void onCatalogUpdated(ConsumerRecord<String, String> record, Acknowledgment acknowledgment) {
        CatalogUpdatedEvent event = parseEvent(record.value());
        if (!Long.toString(event.newVersion()).equals(record.key())) {
            throw new IllegalArgumentException("CatalogUpdated Kafka key must match newVersion.");
        }
        incrementalSyncService.process(event);
        // Commit the Kafka offset only after the local transaction succeeds.
        acknowledgment.acknowledge();
    }

    private CatalogUpdatedEvent parseEvent(String payload) {
        try {
            return objectMapper.readValue(payload, CatalogUpdatedEvent.class);
        } catch (JsonProcessingException | IllegalArgumentException exception) {
            throw new IllegalArgumentException("CatalogUpdated payload is invalid.", exception);
        }
    }
}
