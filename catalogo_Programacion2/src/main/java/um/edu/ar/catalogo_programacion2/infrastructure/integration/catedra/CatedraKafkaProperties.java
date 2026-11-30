package um.edu.ar.catalogo_programacion2.infrastructure.integration.catedra;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.catedra.kafka")
public record CatedraKafkaProperties(
    String bootstrapServers,
    String consumerGroupId,
    String catalogTopic
) {
}
