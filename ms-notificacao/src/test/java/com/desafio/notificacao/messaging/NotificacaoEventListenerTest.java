package com.desafio.notificacao.messaging;

import com.desafio.common.events.LembreteTarefaEvent;
import com.desafio.common.events.TarefaVencidaEvent;
import com.desafio.notificacao.service.EmailService;
import com.desafio.notificacao.service.NotificacaoService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class NotificacaoEventListenerTest {

    @Mock
    private NotificacaoService notificacaoService;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private NotificacaoEventListener listener;

    @Test
    void onLembreteTarefaCreatesNotificationAndSendsEmail() {
        LembreteTarefaEvent event = new LembreteTarefaEvent(
                12L, "Entregar relatorio", LocalDate.of(2026, 12, 15), "Ana", "ana@empresa.com");

        listener.onLembreteTarefa(event);

        verify(notificacaoService).criarNotificacaoTipada(
                eq("ana@empresa.com"), eq(12L), contains("Entregar relatorio"), eq("LEMBRETE_PRAZO"));
        verify(emailService).enviarEmail(
                eq("ana@empresa.com"), contains("Entregar relatorio"), contains("vence amanhã"));
    }

    @Test
    void onLembreteTarefaUsesAiGeneratedMessageWhenPresent() {
        LembreteTarefaEvent event = new LembreteTarefaEvent(
                12L, "Entregar relatorio", LocalDate.of(2026, 12, 15), "Ana", "ana@empresa.com",
                "⏰ Amanhã vence o relatório: feche os números hoje.");

        listener.onLembreteTarefa(event);

        verify(notificacaoService).criarNotificacaoTipada(
                "ana@empresa.com", 12L, "⏰ Amanhã vence o relatório: feche os números hoje.", "LEMBRETE_PRAZO");
    }

    @Test
    void onTarefaVencidaNotifiesUserAndAdmin() {
        TarefaVencidaEvent event = new TarefaVencidaEvent(
                15L, "Deploy API", LocalDate.of(2026, 12, 10), "Carlos", "carlos@empresa.com");

        listener.onTarefaVencida(event);

        verify(notificacaoService).criarNotificacaoPrazoVencido("carlos@empresa.com", 15L, "Deploy API");
        verify(notificacaoService).criarNotificacaoParaAdmin(eq(15L), contains("Deploy API"));
        verify(emailService).enviarEmail(eq("carlos@empresa.com"), contains("Deploy API"), contains("venceu"));
    }
}
