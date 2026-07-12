--liquibase formatted sql

--changeset dynamic-report:0001-create-mt-metadata
CREATE TABLE IF NOT EXISTS mt_metadata (
    id           UUID DEFAULT gen_random_uuid() NOT NULL,
    created_at   TIMESTAMP WITHOUT TIME ZONE     NOT NULL,
    updated_at   TIMESTAMP WITHOUT TIME ZONE     NOT NULL,
    enabled      BOOLEAN                         NOT NULL DEFAULT TRUE,
    report_name  VARCHAR(255)                    NOT NULL,
    entity_name  VARCHAR(255),
    display_name VARCHAR(255),
    CONSTRAINT pk_mt_metadata PRIMARY KEY (id),
    CONSTRAINT uc_mt_metadata_report_name UNIQUE (report_name)
);
