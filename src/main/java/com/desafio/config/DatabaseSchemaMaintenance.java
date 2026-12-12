package com.desafio.config;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class DatabaseSchemaMaintenance {

    private final JdbcTemplate jdbcTemplate;

    @EventListener(ApplicationReadyEvent.class)
    public void ajustarSchemaLegado() {
        try {
            jdbcTemplate.execute("ALTER TABLE tarefa ALTER COLUMN id_pessoa DROP NOT NULL");
            jdbcTemplate.execute("ALTER TABLE tarefa ALTER COLUMN finalizado SET DEFAULT false");
            jdbcTemplate.execute("ALTER TABLE tarefa ALTER COLUMN em_andamento SET DEFAULT false");
            jdbcTemplate.execute("ALTER TABLE tarefa ALTER COLUMN notificacao_vencimento_enviada SET DEFAULT false");
        } catch (Exception ex) {
            log.warn("Nao foi possivel aplicar ajustes de schema legado automaticamente: {}", ex.getMessage());
        }
    }
}
