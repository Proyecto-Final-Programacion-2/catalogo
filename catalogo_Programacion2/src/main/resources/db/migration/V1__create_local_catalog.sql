-- Copia local del catálogo oficial; los IDs se conservan desde el origen.
CREATE TABLE professional_category (
    id BIGINT PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    description VARCHAR(4000),
    enabled BOOLEAN NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT ck_professional_category_name CHECK (length(trim(name)) > 0)
);

-- Cada profesional pertenece a una categoría; la FK impide referencias huérfanas.
CREATE TABLE professional (
    id BIGINT PRIMARY KEY,
    category_id BIGINT NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    enabled BOOLEAN NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_professional_category
        FOREIGN KEY (category_id) REFERENCES professional_category (id),
    CONSTRAINT ck_professional_first_name CHECK (length(trim(first_name)) > 0),
    CONSTRAINT ck_professional_last_name CHECK (length(trim(last_name)) > 0)
);

-- Agenda semanal expresada por día, rango horario y duración de cada turno.
CREATE TABLE weekly_schedule (
    id BIGINT PRIMARY KEY,
    professional_id BIGINT NOT NULL,
    day_of_week VARCHAR(10) NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    slot_duration_minutes INTEGER NOT NULL,
    enabled BOOLEAN NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_weekly_schedule_professional
        FOREIGN KEY (professional_id) REFERENCES professional (id),
    CONSTRAINT ck_weekly_schedule_day
        CHECK (day_of_week IN ('MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY')),
    CONSTRAINT ck_weekly_schedule_time CHECK (end_time > start_time),
    CONSTRAINT ck_weekly_schedule_duration CHECK (slot_duration_minutes > 0)
);

-- Se limita a una fila (id=1); la integración avanzará su versión tras aplicar el snapshot completo.
CREATE TABLE catalog_sync_state (
    id INTEGER PRIMARY KEY,
    version BIGINT NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT ck_catalog_sync_state_singleton CHECK (id = 1),
    CONSTRAINT ck_catalog_sync_state_version CHECK (version >= 0)
);

CREATE INDEX idx_professional_category_enabled ON professional (category_id, enabled);
CREATE INDEX idx_weekly_schedule_professional_day ON weekly_schedule (professional_id, day_of_week);

INSERT INTO catalog_sync_state (id, version, updated_at)
VALUES (1, 0, CURRENT_TIMESTAMP);
