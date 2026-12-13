package com.desafio.notificacao.messaging;

import com.desafio.common.events.*;
import com.desafio.notificacao.service.EmailService;
import com.desafio.notificacao.service.NotificacaoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificacaoEventListener {

    private final NotificacaoService notificacaoService;
    private final EmailService emailService;

    @RabbitListener(queues = RabbitConstants.QUEUE_TAREFA_CRIADA)
    public void onTarefaCriada(TarefaCriadaEvent event) {
        if (event == null) {
            return;
        }
        log.info("[Evento TarefaCriada] id={}, titulo={}, departamento={}",
                event.getTarefaId(), event.getTitulo(), event.getDepartamento());
    }

    @RabbitListener(queues = RabbitConstants.QUEUE_USUARIO_ALOCADO)
    public void onUsuarioAlocado(UsuarioAlocadoEvent event) {
        if (event == null || event.getPessoaEmail() == null) {
            return;
        }
        String msg = "📌 Você foi alocado(a) na tarefa \"" + event.getTarefaTitulo() + "\".";
        notificacaoService.criarNotificacao(event.getPessoaEmail(), event.getTarefaId(), msg);
        emailService.enviarEmail(event.getPessoaEmail(), "Nova alocação: " + event.getTarefaTitulo(), msg);
    }

    @RabbitListener(queues = RabbitConstants.QUEUE_LEMBRETE_TAREFA)
    public void onLembreteTarefa(LembreteTarefaEvent event) {
        if (event == null || event.getPessoaEmail() == null) {
            return;
        }
        String msg = event.getMensagem() != null && !event.getMensagem().isBlank()
                ? event.getMensagem()
                : "⏰ Lembrete: A tarefa '" + event.getTarefaTitulo()
                + "' vence amanhã! Prazo: " + event.getPrazo();
        notificacaoService.criarNotificacaoTipada(
                event.getPessoaEmail(), event.getTarefaId(), msg, "LEMBRETE_PRAZO");
        emailService.enviarEmail(event.getPessoaEmail(), "Lembrete de prazo: " + event.getTarefaTitulo(), msg);
    }

    @RabbitListener(queues = RabbitConstants.QUEUE_TAREFA_VENCIDA)
    public void onTarefaVencida(TarefaVencidaEvent event) {
        if (event == null || event.getPessoaEmail() == null) {
            return;
        }
        notificacaoService.criarNotificacaoPrazoVencido(
                event.getPessoaEmail(), event.getTarefaId(), event.getTarefaTitulo());
        notificacaoService.criarNotificacaoParaAdmin(
                event.getTarefaId(),
                "🚨 Tarefa \"" + event.getTarefaTitulo() + "\" venceu. Colaborador: "
                        + event.getPessoaNome() + " (" + event.getPessoaEmail() + ")");
        emailService.enviarEmail(
                event.getPessoaEmail(),
                "Prazo vencido: " + event.getTarefaTitulo(),
                "A tarefa \"" + event.getTarefaTitulo() + "\" venceu em " + event.getPrazo()
                        + ". Acesse o painel para responder ao administrador.");
    }

    @RabbitListener(queues = RabbitConstants.QUEUE_NOTIFICACAO_SOLICITADA)
    public void onNotificacaoSolicitada(NotificacaoSolicitadaEvent event) {
        if (event == null) {
            return;
        }
        if (event.isParaAdmin()) {
            notificacaoService.criarNotificacaoParaAdmin(event.getTarefaId(), event.getMensagem());
            return;
        }
        if (event.getTipo() != null && !event.getTipo().isBlank()) {
            notificacaoService.criarNotificacaoTipada(
                    event.getDestinatarioEmail(), event.getTarefaId(), event.getMensagem(), event.getTipo());
        } else {
            notificacaoService.criarNotificacao(
                    event.getDestinatarioEmail(), event.getTarefaId(), event.getMensagem());
        }
        if (event.isEnviarEmail() && event.getDestinatarioEmail() != null) {
            emailService.enviarEmail(
                    event.getDestinatarioEmail(),
                    event.getAssuntoEmail() != null ? event.getAssuntoEmail() : "Atualização de Tarefa",
                    event.getMensagem());
        }
    }
}
