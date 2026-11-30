ALTER TABLE members
    ADD COLUMN created_at TIMESTAMP(6) NULL,
    ADD COLUMN updated_at TIMESTAMP(6) NULL,
    ADD COLUMN created_by VARCHAR(50) NULL,
    ADD COLUMN updated_by VARCHAR(50) NULL;

UPDATE members
SET created_at = CURRENT_TIMESTAMP(6),
    updated_at = CURRENT_TIMESTAMP(6),
    created_by = 'system',
    updated_by = 'system';

ALTER TABLE members
    MODIFY COLUMN created_at TIMESTAMP(6) NOT NULL,
    MODIFY COLUMN updated_at TIMESTAMP(6) NOT NULL,
    MODIFY COLUMN created_by VARCHAR(50) NOT NULL,
    MODIFY COLUMN updated_by VARCHAR(50) NOT NULL;

ALTER TABLE members_aud
    ADD COLUMN created_at TIMESTAMP(6) NULL,
    ADD COLUMN updated_at TIMESTAMP(6) NULL,
    ADD COLUMN created_by VARCHAR(50) NULL,
    ADD COLUMN updated_by VARCHAR(50) NULL;
