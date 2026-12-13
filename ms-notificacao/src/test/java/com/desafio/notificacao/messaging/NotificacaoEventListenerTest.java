package com.desafio.notificacao.messaging;

import com.desafio.common.events.LembreteTarefaEvent;
import com.desafio.common.events.TarefaVencidaEvent;
import com.desafio.notificacao.service.EmailService;
import com.desafio.notificacao.service.NotificacaoService;
import com.desafio.notificacao.service.WebPushService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificacaoEventListenerTest {

    @Mock
    private NotificacaoService notificacaoService;

    @Mock
    private EmailService emailService;

    @Mock
    private WebPushService webPushService;

    @InjectMocks
    private NotificacaoEventListener listener;

    @Test
    void onLembreteTarefaCreatesNotificationSendsEmailAndPush() {
        LembreteTarefaEvent event = new LembreteTarefaEvent(
                12L, "Entregar relatorio", LocalDate.of(2026, 12, 15), "Ana", "ana@empresa.com");
        when(notificacaoService.criarLembretePrazo(eq("ana@empresa.com"), eq(12L), contains("Entregar relatorio")))
                .thenReturn(true);
        when(notificacaoService.contarLembretesPendentes("ana@empresa.com")).thenReturn(2L);

        listener.onLembreteTarefa(event);

        verify(emailService).enviarEmail(
                eq("ana@empresa.com"), contains("Entregar relatorio"), contains("vence amanhã"));
        verify(webPushService).enviar(
                eq("ana@empresa.com"), contains("Entregar relatorio"), contains("vence amanhã"), eq(12L), eq(2L));
    }

    @Test
    void onLembreteTarefaUsesAiMessageWhenPresent() {
        LembreteTarefaEvent event = new LembreteTarefaEvent(
                13L, "Fechar sprint", LocalDate.of(2026, 12, 15), "Ana", "ana@empresa.com",
                "Revise os testes pendentes de \"Fechar sprint\" ainda hoje.");
        when(notificacaoService.criarLembretePrazo(eq("ana@empresa.com"), eq(13L), contains("Revise os testes")))
                .thenReturn(true);

        listener.onLembreteTarefa(event);

        verify(webPushService).enviar(
                eq("ana@empresa.com"), contains("Fechar sprint"), contains("Revise os testes"), eq(13L), anyLong());
    }

    @Test
    void onLembreteTarefaIgnoresDuplicatedReminder() {
        LembreteTarefaEvent event = new LembreteTarefaEvent(
                12L, "Entregar relatorio", LocalDate.of(2026, 12, 15), "Ana", "ana@empresa.com");
        when(notificacaoService.criarLembretePrazo(eq("ana@empresa.com"), eq(12L), anyString())).thenReturn(false);

        listener.onLembreteTarefa(event);

        verify(emailService, never()).enviarEmail(anyString(), anyString(), anyString());
        verifyNoInteractions(webPushService);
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
