CREATE TABLE IF NOT EXISTS departamento (
    id                  BIGSERIAL PRIMARY KEY,
    titulo              VARCHAR(255),
    ordem_apresentacao  BIGINT
);
