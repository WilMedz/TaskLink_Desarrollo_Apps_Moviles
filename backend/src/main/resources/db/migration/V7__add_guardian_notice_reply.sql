ALTER TABLE guardian_notices
    ADD COLUMN guardian_reply VARCHAR(2000);

ALTER TABLE guardian_notices
    ADD COLUMN replied_at TIMESTAMP(6) WITH TIME ZONE;
