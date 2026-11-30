ALTER TABLE members
    ADD COLUMN deleted_at TIMESTAMP(6) NULL;

ALTER TABLE members_aud
    ADD COLUMN deleted_at TIMESTAMP(6) NULL;
