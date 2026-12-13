-- Cache do alerta D-1 gerado pela IA: evita chamar a IA a cada execucao do scheduler.
ALTER TABLE tarefa ADD COLUMN IF NOT EXISTS lembrete_prazo DATE;
ALTER TABLE tarefa ADD COLUMN IF NOT EXISTS lembrete_mensagem VARCHAR(1000);
