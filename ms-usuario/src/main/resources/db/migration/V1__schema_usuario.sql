CREATE TABLE IF NOT EXISTS pessoa (
    id                   BIGSERIAL PRIMARY KEY,
    nome                 VARCHAR(255),
    email                VARCHAR(255) UNIQUE,
    id_departamento      BIGINT,
    departamento_titulo  VARCHAR(255),
    ordem_apresentacao   BIGINT
);

CREATE INDEX IF NOT EXISTS idx_pessoa_email ON pessoa(email);
CREATE INDEX IF NOT EXISTS idx_pessoa_nome  ON pessoa(nome);
CREATE INDEX IF NOT EXISTS idx_pessoa_departamento ON pessoa(id_departamento);
