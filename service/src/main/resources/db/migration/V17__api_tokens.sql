CREATE TABLE api_tokens
(
    id           UUID                        NOT NULL,
    name         VARCHAR(255)                NOT NULL,
    token_hash   VARCHAR(64)                 NOT NULL,
    owner_id     BIGINT                      NOT NULL,
    created_at   TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    expires_at   TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    last_used_at TIMESTAMP(6) WITH TIME ZONE,
    revoked_at   TIMESTAMP(6) WITH TIME ZONE,
    CONSTRAINT pk_api_tokens PRIMARY KEY (id)
);

ALTER TABLE api_tokens
    ADD CONSTRAINT uc_api_tokens_token_hash UNIQUE (token_hash);

ALTER TABLE api_tokens
    ADD CONSTRAINT FK_API_TOKENS_ON_OWNER FOREIGN KEY (owner_id) REFERENCES users (id);
