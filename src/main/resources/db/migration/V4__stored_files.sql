CREATE TABLE stored_files (
                              id             UUID         PRIMARY KEY DEFAULT uuidv7(),
                              user_id        UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
                              application_id UUID         REFERENCES job_applications (id) ON DELETE SET NULL,
                              storage_key    VARCHAR(255) NOT NULL,
                              original_name  VARCHAR(255) NOT NULL,
                              mime_type      VARCHAR(100) NOT NULL,
                              size_bytes     BIGINT       NOT NULL,
                              status         VARCHAR(20)  NOT NULL,
                              created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),

                              CONSTRAINT uq_stored_files_storage_key UNIQUE (storage_key),
                              CONSTRAINT ck_stored_files_status CHECK (status IN ('PENDING', 'ATTACHED', 'DELETING')),
                              CONSTRAINT ck_stored_files_size CHECK (size_bytes > 0)
);

CREATE INDEX idx_stored_files_user_id ON stored_files (user_id);
CREATE INDEX idx_stored_files_application_id ON stored_files (application_id);
CREATE INDEX idx_stored_files_status_created ON stored_files (status, created_at);