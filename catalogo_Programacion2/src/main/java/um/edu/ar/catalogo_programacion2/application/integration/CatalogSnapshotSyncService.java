package um.edu.ar.catalogo_programacion2.application.integration;

import org.springframework.stereotype.Service;

@Service
public class CatalogSnapshotSyncService implements SynchronizeCatalogSnapshotUseCase {

    private final CatedraCatalogPort catedraCatalogPort;
    private final CatalogSnapshotStore catalogSnapshotStore;

    public CatalogSnapshotSyncService(
        CatedraCatalogPort catedraCatalogPort,
        CatalogSnapshotStore catalogSnapshotStore
    ) {
        this.catedraCatalogPort = catedraCatalogPort;
        this.catalogSnapshotStore = catalogSnapshotStore;
    }

    @Override
    public long synchronize() {
        // La descarga ocurre fuera de la transacción para no retener una conexión durante la llamada HTTP.
        CatedraSnapshot snapshot = catedraCatalogPort.fetchSnapshot();
        catalogSnapshotStore.replaceSnapshot(snapshot);
        return snapshot.snapshotVersion();
    }
}
