CREATE INDEX IF NOT EXISTS idx_notificacao_destinatario_lida
    ON notificacao(destinatario_email, lida);
