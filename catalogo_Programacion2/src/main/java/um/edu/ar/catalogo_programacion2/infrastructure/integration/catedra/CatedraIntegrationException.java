package um.edu.ar.catalogo_programacion2.infrastructure.integration.catedra;

public class CatedraIntegrationException extends RuntimeException {

    public enum Kind {
        CONFIGURATION,
        AUTHENTICATION,
        REQUEST_REJECTED,
        REMOTE_FAILURE,
        UNAVAILABLE,
        TIMEOUT,
        INVALID_RESPONSE
    }

    private final Kind kind;

    public CatedraIntegrationException(Kind kind, String message) {
        super(message);
        this.kind = kind;
    }

    public CatedraIntegrationException(Kind kind, String message, Throwable cause) {
        super(message, cause);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }
}
