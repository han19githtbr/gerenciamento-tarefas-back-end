package com.desafio.tarefas.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnthropicServiceTest {

    // 2026-12-14 é uma segunda-feira
    private static final LocalDate SEGUNDA = LocalDate.of(2026, 12, 14);

    @Test
    void adicionarDiasUteisPulaFimDeSemana() {
        // segunda + 5 dias úteis = segunda seguinte
        assertEquals(LocalDate.of(2026, 12, 21), AnthropicService.adicionarDiasUteis(SEGUNDA, 5));
        // sexta + 1 dia útil = segunda
        assertEquals(LocalDate.of(2026, 12, 21), AnthropicService.adicionarDiasUteis(LocalDate.of(2026, 12, 18), 1));
        // segunda + 1 = terça
        assertEquals(LocalDate.of(2026, 12, 15), AnthropicService.adicionarDiasUteis(SEGUNDA, 1));
    }

    @Test
    void adicionarDiasUteisNuncaTerminaEmFimDeSemana() {
        for (int dias = 0; dias <= 40; dias++) {
            for (int offset = 0; offset < 7; offset++) {
                LocalDate resultado = AnthropicService.adicionarDiasUteis(SEGUNDA.plusDays(offset), dias);
                assertFalse(resultado.getDayOfWeek().getValue() >= 6,
                        "Data " + resultado + " caiu no fim de semana");
            }
        }
    }

    @Test
    void limparDescricaoRemoveMarkdownELimitaTamanho() {
        String suja = "**Objetivo:** organizar o `backlog`\n- Escopo: levantar itens\n# Entrega: lista priorizada";
        String limpa = AnthropicService.limparDescricao(suja);
        assertFalse(limpa.contains("*"));
        assertFalse(limpa.contains("`"));
        assertFalse(limpa.contains("#"));
        assertTrue(limpa.startsWith("Objetivo:"));

        String longa = "a".repeat(2000);
        assertTrue(AnthropicService.limparDescricao(longa).length() <= 900);
    }
}
