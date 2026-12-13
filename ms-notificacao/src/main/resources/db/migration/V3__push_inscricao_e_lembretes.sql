-- Mensagens geradas pela IA podem passar de 255 caracteres.
ALTER TABLE notificacao ALTER COLUMN mensagem TYPE VARCHAR(1000);

CREATE INDEX IF NOT EXISTS idx_notificacao_dest_tipo_lida
    ON notificacao(destinatario_email, tipo, lida);

-- Inscricoes Web Push (um registro por navegador/dispositivo do usuario).
CREATE TABLE IF NOT EXISTS push_inscricao (
    id            BIGSERIAL PRIMARY KEY,
    email         VARCHAR(255) NOT NULL,
    endpoint      VARCHAR(1000) NOT NULL,
    p256dh        VARCHAR(255) NOT NULL,
    auth          VARCHAR(255) NOT NULL,
    user_agent    VARCHAR(255),
    data_criacao  TIMESTAMP
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_push_inscricao_endpoint ON push_inscricao(endpoint);
CREATE INDEX IF NOT EXISTS idx_push_inscricao_email ON push_inscricao(email);
