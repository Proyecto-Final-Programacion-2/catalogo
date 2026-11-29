package um.edu.ar.catalogo_programacion2.infrastructure.integration.catedra;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "app.catedra.rest")
public record CatedraRestProperties(
    String baseUrl,
    String technicalJwt,
    Duration connectTimeout,
    Duration readTimeout
) {
    public CatedraRestProperties {
        connectTimeout = connectTimeout == null ? Duration.ofSeconds(3) : connectTimeout;
        readTimeout = readTimeout == null ? Duration.ofSeconds(5) : readTimeout;
        if (connectTimeout.isNegative() || connectTimeout.isZero()
            || readTimeout.isNegative() || readTimeout.isZero()) {
            throw new IllegalArgumentException("REST timeouts must be positive.");
        }
    }

    @Override
    public String toString() {
        return "CatedraRestProperties[baseUrl="
            + (baseUrl == null || baseUrl.isBlank() ? "not-configured" : "configured")
            + ", technicalJwt="
            + (technicalJwt == null || technicalJwt.isBlank() ? "not-configured" : "<redacted>")
            + ", connectTimeout=" + connectTimeout
            + ", readTimeout=" + readTimeout + "]";
    }
}
