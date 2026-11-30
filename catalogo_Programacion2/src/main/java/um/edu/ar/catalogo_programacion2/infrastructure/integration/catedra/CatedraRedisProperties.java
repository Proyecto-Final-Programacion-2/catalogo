package um.edu.ar.catalogo_programacion2.infrastructure.integration.catedra;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "app.catedra.redis")
public record CatedraRedisProperties(
    String host,
    @DefaultValue("6379") int port,
    String username,
    String password
) {
    public CatedraRedisProperties {
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Redis port must be between 1 and 65535.");
        }
    }

    @Override
    public String toString() {
        return "CatedraRedisProperties[host="
            + (host == null || host.isBlank() ? "not-configured" : "configured")
            + ", port=" + port
            + ", username=" + (username == null || username.isBlank() ? "not-configured" : "configured")
            + ", password=" + (password == null || password.isBlank() ? "not-configured" : "<redacted>")
            + "]";
    }
}
