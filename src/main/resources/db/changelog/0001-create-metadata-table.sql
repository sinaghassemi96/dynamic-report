CREATE TABLE IF NOT EXISTS mt_metadata (
    id UUID DEFAULT gen_random_uuid() NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    enabled BOOLEAN NOT NULL,
    entity_name VARCHAR(255),
    display_name VARCHAR(255),
    CONSTRAINT pk_mt_metadata PRIMARY KEY (id)
    );