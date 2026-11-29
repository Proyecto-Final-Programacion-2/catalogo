package um.edu.ar.catalogo_programacion2.infrastructure.integration.catedra;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(CatedraRestProperties.class)
public class CatedraRestClientConfiguration {

    @Bean
    RestClient catedraRestClient(CatedraRestProperties properties) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(properties.connectTimeout());
        requestFactory.setReadTimeout(properties.readTimeout());
        return RestClient.builder()
            .requestFactory(requestFactory)
            .build();
    }
}
