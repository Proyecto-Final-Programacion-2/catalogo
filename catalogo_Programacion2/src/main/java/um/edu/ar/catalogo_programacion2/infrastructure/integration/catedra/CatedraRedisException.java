package um.edu.ar.catalogo_programacion2.infrastructure.integration.catedra;

public class CatedraRedisException extends RuntimeException {

    public enum Kind {
        UNAVAILABLE,
        MISSING_DATA,
        INVALID_DATA
    }

    private final Kind kind;

    public CatedraRedisException(Kind kind, String message) {
        super(message);
        this.kind = kind;
    }

    public CatedraRedisException(Kind kind, String message, Throwable cause) {
        super(message, cause);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }
}
