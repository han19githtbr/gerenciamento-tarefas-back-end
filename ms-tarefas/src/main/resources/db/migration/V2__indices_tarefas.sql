CREATE INDEX IF NOT EXISTS idx_tarefa_prazo_finalizado
    ON tarefa(prazo, finalizado);

CREATE INDEX IF NOT EXISTS idx_tarefa_departamento
    ON tarefa(id_departamento);

CREATE INDEX IF NOT EXISTS idx_mensagem_tarefa_respondida
    ON mensagem(id_tarefa, respondida);
