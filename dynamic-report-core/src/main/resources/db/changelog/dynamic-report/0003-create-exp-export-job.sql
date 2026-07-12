--liquibase formatted sql

--changeset dynamic-report:0003-create-exp-export-job
CREATE TABLE IF NOT EXISTS exp_export_job (
    id              UUID DEFAULT gen_random_uuid() NOT NULL,
    created_at      TIMESTAMP WITHOUT TIME ZONE     NOT NULL,
    updated_at      TIMESTAMP WITHOUT TIME ZONE     NOT NULL,
    enabled         BOOLEAN                         NOT NULL DEFAULT TRUE,
    report_name     VARCHAR(255),
    request_payload TEXT                            NOT NULL,
    status          VARCHAR(255),
    total_rows      BIGINT,
    processed_rows  BIGINT                          NOT NULL DEFAULT 0,
    file_path       VARCHAR(255),
    error_message   TEXT,
    CONSTRAINT pk_exp_export_job PRIMARY KEY (id)
);
