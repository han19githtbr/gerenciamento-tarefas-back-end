CREATE TABLE IF NOT EXISTS tarefa (
    id                              BIGSERIAL PRIMARY KEY,
    titulo                          VARCHAR(255),
    descricao                       VARCHAR(255),
    prazo                           DATE,
    id_departamento                 BIGINT,
    departamento_titulo             VARCHAR(255),
    id_pessoa                       BIGINT,
    pessoa_nome                     VARCHAR(255),
    pessoa_email                    VARCHAR(255),
    finalizado                      BOOLEAN NOT NULL DEFAULT FALSE,
    em_andamento                    BOOLEAN NOT NULL DEFAULT FALSE,
    notificacao_vencimento_enviada  BOOLEAN NOT NULL DEFAULT FALSE,
    data_criacao                    TIMESTAMP,
    data_conclusao                  DATE,
    ordem_apresentacao              BIGINT
);

CREATE TABLE IF NOT EXISTS mensagem (
    id               BIGSERIAL PRIMARY KEY,
    id_tarefa        BIGINT REFERENCES tarefa(id),
    remetente_email  VARCHAR(255),
    texto            VARCHAR(255),
    resposta         VARCHAR(255),
    admin_email      VARCHAR(255),
    data_criacao     TIMESTAMP,
    data_resposta    TIMESTAMP,
    respondida       BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS tarefa_alocacao (
    id             BIGSERIAL PRIMARY KEY,
    id_tarefa      BIGINT NOT NULL REFERENCES tarefa(id),
    id_pessoa      BIGINT NOT NULL,
    pessoa_nome    VARCHAR(255),
    pessoa_email   VARCHAR(255),
    data_alocacao  TIMESTAMP,
    CONSTRAINT uq_tarefa_pessoa UNIQUE (id_tarefa, id_pessoa)
);
