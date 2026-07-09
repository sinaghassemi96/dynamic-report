CREATE TABLE IF NOT EXISTS mt_metadata_column (
    id UUID DEFAULT gen_random_uuid() NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    enabled BOOLEAN NOT NULL,
    report_name VARCHAR(255),
    logical_name VARCHAR(255),
    entity_name VARCHAR(255),
    path VARCHAR(255),
    display_en VARCHAR(255),
    display_fa VARCHAR(255),
    data_type VARCHAR(255),
    filterable BOOLEAN NOT NULL,
    sortable BOOLEAN NOT NULL,
    exportable BOOLEAN NOT NULL,
    joinable BOOLEAN NOT NULL,
    visible BOOLEAN NOT NULL,
    CONSTRAINT pk_mt_metadata_column PRIMARY KEY (id)
    );