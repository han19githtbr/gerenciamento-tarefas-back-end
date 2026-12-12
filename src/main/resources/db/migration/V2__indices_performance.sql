-- V2: Indices para consultas frequentes de tarefas, notificacoes e mensagens.

CREATE INDEX IF NOT EXISTS idx_tarefa_prazo_finalizado
    ON tarefa(prazo, finalizado);

CREATE INDEX IF NOT EXISTS idx_notificacao_destinatario_lida
    ON notificacao(destinatario_email, lida);

CREATE INDEX IF NOT EXISTS idx_mensagem_tarefa_respondida
    ON mensagem(id_tarefa, respondida);
