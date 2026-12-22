ALTER TABLE job_applications
    ADD COLUMN app_index    INTEGER      NOT NULL,
    ADD COLUMN company      VARCHAR(200) NOT NULL,
    ADD COLUMN position     VARCHAR(200) NOT NULL,
    ADD COLUMN applied_date DATE         NOT NULL,
    ADD COLUMN status       VARCHAR(20)  NOT NULL,
    ADD COLUMN notes        TEXT;

ALTER TABLE job_applications
    ADD CONSTRAINT uq_job_applications_user_index UNIQUE (user_id, app_index),
    ADD CONSTRAINT ck_job_applications_status
        CHECK (status IN ('APPLIED', 'ASSESSMENT', 'INTERVIEW', 'OFFER', 'REJECTED'));

-- one row per user; the last index handed out, never reused after a delete
CREATE TABLE application_counters (
                                      user_id    UUID    PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
                                      last_index INTEGER NOT NULL DEFAULT 0
);