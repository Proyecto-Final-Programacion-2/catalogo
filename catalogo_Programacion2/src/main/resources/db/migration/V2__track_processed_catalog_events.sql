CREATE TABLE processed_catalog_event (
    event_id VARCHAR(200) PRIMARY KEY,
    catalog_version BIGINT NOT NULL,
    processed_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT ck_processed_catalog_event_version CHECK (catalog_version > 0)
);

CREATE INDEX idx_processed_catalog_event_version ON processed_catalog_event (catalog_version);
