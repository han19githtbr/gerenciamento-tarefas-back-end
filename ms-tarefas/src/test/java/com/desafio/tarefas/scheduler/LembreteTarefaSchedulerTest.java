package com.desafio.tarefas.scheduler;

import com.desafio.common.events.LembreteTarefaEvent;
import com.desafio.common.events.RabbitConstants;
import com.desafio.tarefas.model.Tarefa;
import com.desafio.tarefas.model.TarefaAlocacao;
import com.desafio.tarefas.repository.TarefaRepository;
import com.desafio.tarefas.service.AnthropicService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.ObjectProvider;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LembreteTarefaSchedulerTest {

    @Mock
    private TarefaRepository tarefaRepository;
    @Mock
    private ObjectProvider<RabbitTemplate> rabbitTemplateProvider;
    @Mock
    private RabbitTemplate rabbitTemplate;
    @Mock
    private AnthropicService anthropicService;

    @Test
    void enviaLembreteComMensagemDaIaEMarcaPrazoComoLembrado() {
        LocalDate amanha = LocalDate.now().plusDays(1);
        Tarefa tarefa = new Tarefa();
        tarefa.setId(7L);
        tarefa.setTitulo("Fechar relatorio");
        tarefa.setPrazo(amanha);

        TarefaAlocacao a1 = new TarefaAlocacao();
        a1.setPessoaNome("Ana");
        a1.setPessoaEmail("ana@empresa.com");
        TarefaAlocacao a2 = new TarefaAlocacao();
        a2.setPessoaNome("Beto");
        a2.setPessoaEmail("beto@empresa.com");
        tarefa.setAlocacoes(List.of(a1, a2));

        when(rabbitTemplateProvider.getIfAvailable()).thenReturn(rabbitTemplate);
        when(tarefaRepository.findTarefasParaLembrete(amanha)).thenReturn(List.of(tarefa));
        when(anthropicService.gerarMensagemLembrete(any(), any(), any(), any(), any()))
                .thenReturn("⏰ Amanhã vence o relatório.");

        new LembreteTarefaScheduler(tarefaRepository, rabbitTemplateProvider, anthropicService)
                .enviarLembretes();

        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(rabbitTemplate, org.mockito.Mockito.times(2)).convertAndSend(
                eq(RabbitConstants.EXCHANGE_TAREFAS), eq(RabbitConstants.RK_LEMBRETE_TAREFA), captor.capture());
        LembreteTarefaEvent evento = (LembreteTarefaEvent) captor.getAllValues().get(0);
        assertEquals("⏰ Amanhã vence o relatório.", evento.getMensagem());
        assertEquals("ana@empresa.com", evento.getPessoaEmail());

        assertEquals(amanha, tarefa.getLembreteD1Prazo());
        verify(tarefaRepository).save(tarefa);
    }

    @Test
    void naoPublicaNadaSemRabbit() {
        when(rabbitTemplateProvider.getIfAvailable()).thenReturn(null);

        new LembreteTarefaScheduler(tarefaRepository, rabbitTemplateProvider, anthropicService)
                .enviarLembretes();

        verify(tarefaRepository, never()).findTarefasParaLembrete(any());
    }
}
