ALTER TABLE audit_logs
    ADD COLUMN entity_uid VARCHAR(128);

ALTER TABLE audit_logs
    ALTER COLUMN entity_id DROP NOT NULL;

ALTER TABLE audit_logs
    DROP CONSTRAINT ck_audit_entity_id;

ALTER TABLE audit_logs
    ADD CONSTRAINT ck_audit_entity_reference CHECK (
        (entity_id IS NOT NULL AND entity_id > 0 AND entity_uid IS NULL)
        OR
        (entity_id IS NULL AND entity_uid IS NOT NULL AND CHAR_LENGTH(TRIM(entity_uid)) > 0)
    );
