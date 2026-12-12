CREATE TABLE IF NOT EXISTS notificacao (
    id                  BIGSERIAL PRIMARY KEY,
    destinatario_email  VARCHAR(255),
    tarefa_id           BIGINT,
    mensagem            VARCHAR(255),
    lida                BOOLEAN NOT NULL DEFAULT FALSE,
    tipo                VARCHAR(255),
    data_criacao        TIMESTAMP
);
