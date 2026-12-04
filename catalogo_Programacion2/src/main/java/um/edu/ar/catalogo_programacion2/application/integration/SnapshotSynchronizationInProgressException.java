package um.edu.ar.catalogo_programacion2.application.integration;

public class SnapshotSynchronizationInProgressException extends RuntimeException {

    public SnapshotSynchronizationInProgressException() {
        super("A catalog snapshot synchronization is already in progress.");
    }
}
