--liquibase formatted sql

--changeset dynamic-report:0002-create-mt-metadata-column
CREATE TABLE IF NOT EXISTS mt_metadata_column (
    id           UUID DEFAULT gen_random_uuid() NOT NULL,
    created_at   TIMESTAMP WITHOUT TIME ZONE     NOT NULL,
    updated_at   TIMESTAMP WITHOUT TIME ZONE     NOT NULL,
    enabled      BOOLEAN                         NOT NULL DEFAULT TRUE,
    report_name  VARCHAR(255),
    logical_name VARCHAR(255),
    entity_name  VARCHAR(255),
    path         VARCHAR(255),
    display_en   VARCHAR(255),
    display_fa   VARCHAR(255),
    data_type    VARCHAR(255),
    filterable   BOOLEAN                         NOT NULL DEFAULT FALSE,
    sortable     BOOLEAN                         NOT NULL DEFAULT FALSE,
    exportable   BOOLEAN                         NOT NULL DEFAULT FALSE,
    visible      BOOLEAN                         NOT NULL DEFAULT FALSE,
    join_type    VARCHAR(255),
    CONSTRAINT pk_mt_metadata_column PRIMARY KEY (id)
);
