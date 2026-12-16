CREATE TABLE users (
                       id                        UUID         PRIMARY KEY DEFAULT uuidv7(),
                       name                      VARCHAR(100) NOT NULL,
                       email                     VARCHAR(254) NOT NULL,
                       password                  VARCHAR(255) NOT NULL,
                       profile_picture           TEXT,
                       profile_picture_public_id VARCHAR(255),
                       is_enabled                BOOLEAN      NOT NULL DEFAULT TRUE,
                       created_at                TIMESTAMPTZ  NOT NULL DEFAULT now(),
                       updated_at                TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX uq_users_email_lower ON users (lower(email));

CREATE TABLE templates (
                           id          UUID         PRIMARY KEY DEFAULT uuidv7(),
                           user_id     UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
                           name        VARCHAR(100) NOT NULL,
                           description TEXT,
                           structure   JSONB        NOT NULL,
                           is_default  BOOLEAN      NOT NULL DEFAULT FALSE,
                           is_deleted  BOOLEAN      NOT NULL DEFAULT FALSE,
                           version     BIGINT       NOT NULL DEFAULT 0,
                           created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
                           updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),

    -- target of the composite FK in job_applications
                           CONSTRAINT uq_templates_id_user UNIQUE (id, user_id),
                           CONSTRAINT ck_templates_structure
                               CHECK (jsonb_typeof(structure -> 'fields') IS NOT DISTINCT FROM 'array')
    );

CREATE INDEX idx_templates_user_id ON templates (user_id);

CREATE UNIQUE INDEX uq_templates_default_per_user
    ON templates (user_id)
    WHERE is_default AND NOT is_deleted;

CREATE TABLE job_applications (
                                  id              UUID        PRIMARY KEY DEFAULT uuidv7(),
                                  user_id         UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
                                  template_id     UUID        NOT NULL,
                                  schema_snapshot JSONB       NOT NULL,
                                  data            JSONB       NOT NULL DEFAULT '{}'::jsonb,
                                  version         BIGINT      NOT NULL DEFAULT 0,
                                  created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
                                  updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),

    -- the template must belong to the same user
                                  CONSTRAINT fk_job_applications_template
                                      FOREIGN KEY (template_id, user_id) REFERENCES templates (id, user_id),
                                  CONSTRAINT ck_job_applications_schema
                                      CHECK (jsonb_typeof(schema_snapshot -> 'fields') IS NOT DISTINCT FROM 'array'),
    CONSTRAINT ck_job_applications_data
        CHECK (jsonb_typeof(data) = 'object')
);

CREATE INDEX idx_job_applications_user_created
    ON job_applications (user_id, created_at DESC);

CREATE INDEX idx_job_applications_template_id
    ON job_applications (template_id);

CREATE TABLE refresh_tokens (
                                id          UUID        PRIMARY KEY DEFAULT uuidv7(),
                                user_id     UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
                                token_hash  VARCHAR(64) NOT NULL,   -- SHA-256 as hex
                                family_id   UUID        NOT NULL,
                                expires_at  TIMESTAMPTZ NOT NULL,
                                revoked_at  TIMESTAMPTZ,
                                replaced_by UUID        REFERENCES refresh_tokens (id) ON DELETE SET NULL,
                                created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),

                                CONSTRAINT uq_refresh_tokens_token_hash UNIQUE (token_hash)
);

CREATE INDEX idx_refresh_tokens_user_id     ON refresh_tokens (user_id);
CREATE INDEX idx_refresh_tokens_family_id   ON refresh_tokens (family_id);
CREATE INDEX idx_refresh_tokens_replaced_by ON refresh_tokens (replaced_by);