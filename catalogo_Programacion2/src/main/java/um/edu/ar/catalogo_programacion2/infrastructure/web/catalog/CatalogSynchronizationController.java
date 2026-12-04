package um.edu.ar.catalogo_programacion2.infrastructure.web.catalog;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import um.edu.ar.catalogo_programacion2.application.integration.CatalogSnapshotSynchronizationCoordinator;
import um.edu.ar.catalogo_programacion2.application.integration.SnapshotSynchronizationInProgressException;
import um.edu.ar.catalogo_programacion2.application.integration.SnapshotSynchronizationStatus;

@RestController
@RequestMapping("/api/catalog/synchronization")
public class CatalogSynchronizationController {

    private final CatalogSnapshotSynchronizationCoordinator synchronizationCoordinator;

    public CatalogSynchronizationController(
        CatalogSnapshotSynchronizationCoordinator synchronizationCoordinator
    ) {
        this.synchronizationCoordinator = synchronizationCoordinator;
    }

    @GetMapping
    public SnapshotSynchronizationStatus status() {
        return synchronizationCoordinator.status();
    }

    @PostMapping("/snapshot")
    public ResponseEntity<SnapshotSynchronizationStatus> synchronizeSnapshot() {
        try {
            SnapshotSynchronizationStatus status = synchronizationCoordinator.synchronize();
            return ResponseEntity
                .status("FAILED".equals(status.state()) ? HttpStatus.BAD_GATEWAY : HttpStatus.OK)
                .body(status);
        } catch (SnapshotSynchronizationInProgressException exception) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }
    }
}
