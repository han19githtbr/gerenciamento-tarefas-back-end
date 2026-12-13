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
import java.time.ZoneId;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Scheduler de tarefas que detecta prazos proximos (D-1) e vencidos,
 * publicando eventos assincronos no RabbitMQ para o ms-notificacao.
 *
 * <p>O alerta D-1 e redigido pela IA (Anthropic Claude) uma unica vez por tarefa/prazo e
 * reaproveitado nas execucoes seguintes; se a IA estiver indisponivel, o ms-notificacao
 * usa um texto padrao.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LembreteTarefaScheduler {

    /** Fuso usado para decidir o que e "amanha" (o servidor costuma rodar em UTC). */
    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private final TarefaRepository tarefaRepository;
    private final ObjectProvider<RabbitTemplate> rabbitTemplateProvider;
    private final AnthropicService anthropicService;

    @Transactional
    @Scheduled(fixedRate = 7_200_000)
    public void enviarLembretes() {
        RabbitTemplate rabbitTemplate = rabbitTemplateProvider.getIfAvailable();
        if (rabbitTemplate == null) {
            return;
        }
        LocalDate amanha = LocalDate.now(FUSO).plusDays(1);
        List<Tarefa> tarefas = tarefaRepository.findTarefasParaLembrete(amanha);

        for (Tarefa tarefa : tarefas) {
            if (tarefa.getAlocacoes() == null || tarefa.getAlocacoes().isEmpty()) {
                continue;
            }
            String mensagemIa = obterMensagemIa(tarefa);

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
                                    al.getPessoaEmail(),
                                    mensagemIa));
                }
            }
        }
    }

    /** Reaproveita o alerta ja gerado para este prazo ou pede um novo a IA. */
    private String obterMensagemIa(Tarefa tarefa) {
        if (tarefa.getPrazo() != null && tarefa.getPrazo().equals(tarefa.getLembretePrazo())
                && tarefa.getLembreteMensagem() != null && !tarefa.getLembreteMensagem().isBlank()) {
            return tarefa.getLembreteMensagem();
        }
        try {
            String equipe = tarefa.getAlocacoes().stream()
                    .map(TarefaAlocacao::getPessoaNome)
                    .filter(n -> n != null && !n.isBlank())
                    .collect(Collectors.joining(", "));
            String status = tarefa.isEmAndamento() ? "Em andamento" : "Pendente (ainda não iniciada)";
            String mensagem = anthropicService.gerarAlertaPrazo(
                    tarefa.getTitulo(),
                    tarefa.getDescricao(),
                    String.valueOf(tarefa.getPrazo()),
                    tarefa.getDepartamentoTitulo(),
                    status,
                    equipe);
            if (mensagem != null && !mensagem.isBlank()) {
                tarefa.setLembretePrazo(tarefa.getPrazo());
                tarefa.setLembreteMensagem(mensagem.length() > 1000 ? mensagem.substring(0, 1000) : mensagem);
                tarefaRepository.save(tarefa);
                return tarefa.getLembreteMensagem();
            }
        } catch (Exception e) {
            log.warn("Falha ao gerar alerta da IA para a tarefa {}: {}", tarefa.getId(), e.getMessage());
        }
        return null;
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
