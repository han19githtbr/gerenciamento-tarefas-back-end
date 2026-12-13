CREATE TABLE IF NOT EXISTS push_subscription (
    id          BIGSERIAL PRIMARY KEY,
    email       VARCHAR(255) NOT NULL,
    endpoint    TEXT NOT NULL,
    p256dh      VARCHAR(255) NOT NULL,
    auth        VARCHAR(255) NOT NULL,
    criado_em   TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_push_subscription_endpoint
    ON push_subscription (md5(endpoint));

CREATE INDEX IF NOT EXISTS idx_push_subscription_email
    ON push_subscription (email);
