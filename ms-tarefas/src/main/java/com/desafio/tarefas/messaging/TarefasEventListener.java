package com.desafio.tarefas.messaging;

import com.desafio.common.events.DepartamentoAtualizadoEvent;
import com.desafio.common.events.PessoaAtualizadaEvent;
import com.desafio.common.events.RabbitConstants;
import com.desafio.tarefas.service.TarefaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class TarefasEventListener {

    private final TarefaService tarefaService;

    @RabbitListener(queues = RabbitConstants.QUEUE_PESSOA_ATUALIZADA_TAREFAS)
    public void onPessoaAtualizada(PessoaAtualizadaEvent event) {
        if (event == null || event.getPessoaId() == null) {
            return;
        }
        log.info("Recebido PessoaAtualizadaEvent: id={}, nome={}", event.getPessoaId(), event.getNome());
        tarefaService.sincronizarPessoa(event.getPessoaId(), event.getNome(), event.getEmail());
    }

    @RabbitListener(queues = RabbitConstants.QUEUE_DEPARTAMENTO_ATUALIZADO_TAREFAS)
    public void onDepartamentoAtualizado(DepartamentoAtualizadoEvent event) {
        if (event == null || event.getDepartamentoId() == null) {
            return;
        }
        log.info("Recebido DepartamentoAtualizadoEvent: id={}, titulo={}",
                event.getDepartamentoId(), event.getTitulo());
        tarefaService.sincronizarDepartamento(event.getDepartamentoId(), event.getTitulo());
    }
}
