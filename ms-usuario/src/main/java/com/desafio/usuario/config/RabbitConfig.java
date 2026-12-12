package com.desafio.usuario.config;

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
    public Queue departamentoAtualizadoUsuarioQueue() {
        return QueueBuilder.durable(RabbitConstants.QUEUE_DEPARTAMENTO_ATUALIZADO_USUARIO).build();
    }

    @Bean
    public Binding bindDepartamentoAtualizadoUsuario(
            Queue departamentoAtualizadoUsuarioQueue,
            TopicExchange tarefasExchange) {
        return BindingBuilder.bind(departamentoAtualizadoUsuarioQueue)
                .to(tarefasExchange)
                .with(RabbitConstants.RK_DEPARTAMENTO_ATUALIZADO);
    }

    @Bean
    public MessageConverter jacksonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
