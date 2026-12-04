package um.edu.ar.catalogo_programacion2.infrastructure.integration.catedra;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisPassword;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;

@Configuration
@EnableConfigurationProperties(CatedraRedisProperties.class)
public class CatedraRedisConfiguration {

    @Bean
    @ConditionalOnExpression("'${app.catedra.redis.host:}' != ''")
    @ConditionalOnMissingBean(ObjectMapper.class)
    ObjectMapper catedraObjectMapper() {
        return new ObjectMapper().findAndRegisterModules();
    }

    @Bean
    @ConditionalOnExpression("'${app.catedra.redis.host:}' != ''")
    LettuceConnectionFactory catedraRedisConnectionFactory(CatedraRedisProperties properties) {
        RedisStandaloneConfiguration server = new RedisStandaloneConfiguration(
            properties.host(),
            properties.port()
        );
        if (properties.username() != null && !properties.username().isBlank()) {
            server.setUsername(properties.username());
        }
        if (properties.password() != null && !properties.password().isBlank()) {
            server.setPassword(RedisPassword.of(properties.password()));
        }
        return new LettuceConnectionFactory(server);
    }
}
