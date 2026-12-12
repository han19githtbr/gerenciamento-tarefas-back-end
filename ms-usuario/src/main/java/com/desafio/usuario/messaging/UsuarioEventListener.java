package com.desafio.usuario.messaging;

import com.desafio.common.events.DepartamentoAtualizadoEvent;
import com.desafio.common.events.RabbitConstants;
import com.desafio.usuario.service.PessoaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class UsuarioEventListener {

    private final PessoaService pessoaService;

    @RabbitListener(queues = RabbitConstants.QUEUE_DEPARTAMENTO_ATUALIZADO_USUARIO)
    public void onDepartamentoAtualizado(DepartamentoAtualizadoEvent event) {
        if (event == null || event.getDepartamentoId() == null) {
            return;
        }
        log.info("Recebido DepartamentoAtualizadoEvent: id={}, titulo={}",
                event.getDepartamentoId(), event.getTitulo());
        pessoaService.sincronizarTituloDepartamento(event.getDepartamentoId(), event.getTitulo());
    }
}
