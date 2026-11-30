package um.edu.ar.catalogo_programacion2.application.integration;

public interface CatedraSyncReadPort {

    CatalogSyncMetadata readMetadata();

    CatalogChanges readChanges(long version);

    ChangedCatalogEntities readChangedEntities(CatalogChanges changes);
}
