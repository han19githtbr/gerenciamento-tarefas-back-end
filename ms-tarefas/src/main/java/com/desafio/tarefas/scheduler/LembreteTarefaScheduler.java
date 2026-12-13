package com.desafio.tarefas.scheduler;

import com.desafio.common.events.LembreteTarefaEvent;
import com.desafio.common.events.RabbitConstants;
import com.desafio.common.events.TarefaVencidaEvent;
import com.desafio.tarefas.model.Tarefa;
import com.desafio.tarefas.model.TarefaAlocacao;
import com.desafio.tarefas.repository.TarefaRepository;
import com.desafio.tarefas.service.AnthropicService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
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
    private final AnthropicService anthropicService;

    /**
     * Lembrete D-1: para cada tarefa que vence amanha e ainda nao foi lembrada para esse prazo,
     * pede a IA um alerta curto e publica um evento por colaborador alocado. O prazo lembrado
     * e gravado na tarefa, entao o scheduler (que roda a cada 2h) nao reenvia o mesmo alerta;
     * se o prazo for prorrogado, o novo prazo volta a gerar lembrete.
     */
    @Transactional
    @Scheduled(fixedRate = 7_200_000)
    public void enviarLembretes() {
        RabbitTemplate rabbitTemplate = rabbitTemplateProvider.getIfAvailable();
        if (rabbitTemplate == null) {
            return;
        }
        LocalDate amanha = LocalDate.now().plusDays(1);
        List<Tarefa> tarefas = tarefaRepository.findTarefasParaLembrete(amanha);

        for (Tarefa tarefa : tarefas) {
            List<String[]> destinatarios = destinatariosDe(tarefa);
            if (destinatarios.isEmpty()) {
                continue;
            }

            String mensagem = anthropicService.gerarMensagemLembrete(
                    tarefa.getTitulo(),
                    tarefa.getDescricao(),
                    String.valueOf(tarefa.getPrazo()),
                    tarefa.getDepartamentoTitulo(),
                    tarefa.isEmAndamento() ? "Em andamento" : "Pendente");

            for (String[] dest : destinatarios) {
                rabbitTemplate.convertAndSend(
                        RabbitConstants.EXCHANGE_TAREFAS,
                        RabbitConstants.RK_LEMBRETE_TAREFA,
                        new LembreteTarefaEvent(
                                tarefa.getId(),
                                tarefa.getTitulo(),
                                tarefa.getPrazo(),
                                dest[0],
                                dest[1],
                                mensagem));
            }

            tarefa.setLembreteD1Prazo(tarefa.getPrazo());
            tarefaRepository.save(tarefa);
        }
    }

    /** Colaboradores alocados (nome, e-mail); cai no responsavel unico legado se nao houver alocacoes. */
    private List<String[]> destinatariosDe(Tarefa tarefa) {
        List<String[]> destinatarios = new ArrayList<>();
        if (tarefa.getAlocacoes() != null) {
            for (TarefaAlocacao al : tarefa.getAlocacoes()) {
                if (al.getPessoaEmail() != null && !al.getPessoaEmail().isBlank()) {
                    destinatarios.add(new String[]{al.getPessoaNome(), al.getPessoaEmail()});
                }
            }
        }
        if (destinatarios.isEmpty() && tarefa.getPessoaEmail() != null && !tarefa.getPessoaEmail().isBlank()) {
            destinatarios.add(new String[]{tarefa.getPessoaNome(), tarefa.getPessoaEmail()});
        }
        return destinatarios;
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
