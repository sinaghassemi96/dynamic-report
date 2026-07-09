ALTER TABLE mt_metadata_column
DROP COLUMN joinable;

ALTER TABLE mt_metadata
ADD COLUMN IF NOT EXISTS join_type varchar(255);