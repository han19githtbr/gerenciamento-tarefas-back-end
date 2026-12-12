package com.desafio.tarefas.scheduler;

import com.desafio.common.events.LembreteTarefaEvent;
import com.desafio.common.events.RabbitConstants;
import com.desafio.common.events.TarefaVencidaEvent;
import com.desafio.tarefas.model.Tarefa;
import com.desafio.tarefas.model.TarefaAlocacao;
import com.desafio.tarefas.repository.TarefaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Scheduler de tarefas que detecta prazos proximos (D-1) e vencidos,
 * publicando eventos assincronos no RabbitMQ para o ms-notificacao.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LembreteTarefaScheduler {

    private final TarefaRepository tarefaRepository;
    private final ObjectProvider<RabbitTemplate> rabbitTemplateProvider;

    @Transactional(readOnly = true)
    @Scheduled(fixedRate = 7_200_000)
    public void enviarLembretes() {
        RabbitTemplate rabbitTemplate = rabbitTemplateProvider.getIfAvailable();
        if (rabbitTemplate == null) {
            return;
        }
        LocalDate amanha = LocalDate.now().plusDays(1);
        List<Tarefa> tarefas = tarefaRepository.findTarefasParaLembrete(amanha);

        for (Tarefa tarefa : tarefas) {
            if (tarefa.getAlocacoes() == null) {
                continue;
            }
            for (TarefaAlocacao al : tarefa.getAlocacoes()) {
                if (al.getPessoaEmail() != null) {
                    rabbitTemplate.convertAndSend(
                            RabbitConstants.EXCHANGE_TAREFAS,
                            RabbitConstants.RK_LEMBRETE_TAREFA,
                            new LembreteTarefaEvent(
                                    tarefa.getId(),
                                    tarefa.getTitulo(),
                                    tarefa.getPrazo(),
                                    al.getPessoaNome(),
                                    al.getPessoaEmail()));
                }
            }
        }
    }

    @Transactional
    @Scheduled(fixedRate = 3_600_000)
    public void notificarVencidas() {
        RabbitTemplate rabbitTemplate = rabbitTemplateProvider.getIfAvailable();
        if (rabbitTemplate == null) {
            return;
        }
        LocalDate hoje = LocalDate.now();
        List<Tarefa> vencidas = tarefaRepository.findVencidas(hoje);

        for (Tarefa tarefa : vencidas) {
            if (tarefa.isNotificacaoVencimentoEnviada()) {
                continue;
            }
            List<TarefaAlocacao> alocacoes = tarefa.getAlocacoes();
            if (alocacoes == null || alocacoes.isEmpty()) {
                continue;
            }

            for (TarefaAlocacao al : alocacoes) {
                if (al.getPessoaEmail() == null) {
                    continue;
                }
                rabbitTemplate.convertAndSend(
                        RabbitConstants.EXCHANGE_TAREFAS,
                        RabbitConstants.RK_TAREFA_VENCIDA,
                        new TarefaVencidaEvent(
                                tarefa.getId(),
                                tarefa.getTitulo(),
                                tarefa.getPrazo(),
                                al.getPessoaNome(),
                                al.getPessoaEmail()));
            }

            tarefa.setNotificacaoVencimentoEnviada(true);
            tarefaRepository.save(tarefa);
        }
    }
}
