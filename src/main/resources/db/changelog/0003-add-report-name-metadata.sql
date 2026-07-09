ALTER TABLE mt_metadata
    ADD COLUMN IF NOT EXISTS report_name varchar(255) DEFAULT '';

ALTER TABLE mt_metadata
    ALTER COLUMN report_name SET NOT NULL;

ALTER TABLE mt_metadata
    ADD CONSTRAINT uc_mt_metadata_report_name UNIQUE (report_name);