ALTER TABLE users ALTER COLUMN password DROP NOT NULL;

CREATE TABLE user_oauth_accounts (
                                     id               UUID         PRIMARY KEY DEFAULT uuidv7(),
                                     user_id          UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
                                     provider         VARCHAR(30)  NOT NULL,
                                     provider_user_id VARCHAR(255) NOT NULL,
                                     created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),

                                     CONSTRAINT uq_oauth_provider_user UNIQUE (provider, provider_user_id)
);

CREATE INDEX idx_oauth_accounts_user_id ON user_oauth_accounts (user_id);