package com.desafio.tarefas.config;

import com.desafio.common.events.RabbitConstants;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    @Bean
    public TopicExchange tarefasExchange() {
        return new TopicExchange(RabbitConstants.EXCHANGE_TAREFAS, true, false);
    }

    @Bean
    public Queue pessoaAtualizadaTarefasQueue() {
        return QueueBuilder.durable(RabbitConstants.QUEUE_PESSOA_ATUALIZADA_TAREFAS).build();
    }

    @Bean
    public Queue departamentoAtualizadoTarefasQueue() {
        return QueueBuilder.durable(RabbitConstants.QUEUE_DEPARTAMENTO_ATUALIZADO_TAREFAS).build();
    }

    @Bean
    public Binding bindPessoaAtualizadaTarefas(Queue pessoaAtualizadaTarefasQueue, TopicExchange tarefasExchange) {
        return BindingBuilder.bind(pessoaAtualizadaTarefasQueue)
                .to(tarefasExchange)
                .with(RabbitConstants.RK_PESSOA_ATUALIZADA);
    }

    @Bean
    public Binding bindDepartamentoAtualizadoTarefas(Queue departamentoAtualizadoTarefasQueue, TopicExchange tarefasExchange) {
        return BindingBuilder.bind(departamentoAtualizadoTarefasQueue)
                .to(tarefasExchange)
                .with(RabbitConstants.RK_DEPARTAMENTO_ATUALIZADO);
    }

    @Bean
    public MessageConverter jacksonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
