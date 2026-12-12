package com.desafio.notificacao.config;

import com.desafio.common.events.RabbitConstants;
import org.springframework.amqp.core.*;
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
    public DirectExchange deadLetterExchange() {
        return new DirectExchange(RabbitConstants.EXCHANGE_DLX, true, false);
    }

    @Bean
    public Queue deadLetterQueue() {
        return QueueBuilder.durable("notificacao.dlq").build();
    }

    @Bean
    public Binding bindDeadLetterQueue(Queue deadLetterQueue, DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(deadLetterQueue).to(deadLetterExchange).with("notificacao.dlq");
    }

    @Bean
    public Queue tarefaCriadaQueue() {
        return durableWithDlq(RabbitConstants.QUEUE_TAREFA_CRIADA);
    }

    @Bean
    public Queue usuarioAlocadoQueue() {
        return durableWithDlq(RabbitConstants.QUEUE_USUARIO_ALOCADO);
    }

    @Bean
    public Queue tarefaVencidaQueue() {
        return durableWithDlq(RabbitConstants.QUEUE_TAREFA_VENCIDA);
    }

    @Bean
    public Queue lembreteTarefaQueue() {
        return durableWithDlq(RabbitConstants.QUEUE_LEMBRETE_TAREFA);
    }

    @Bean
    public Queue notificacaoSolicitadaQueue() {
        return durableWithDlq(RabbitConstants.QUEUE_NOTIFICACAO_SOLICITADA);
    }

    @Bean
    public Binding bindTarefaCriada(Queue tarefaCriadaQueue, TopicExchange tarefasExchange) {
        return BindingBuilder.bind(tarefaCriadaQueue).to(tarefasExchange).with(RabbitConstants.RK_TAREFA_CRIADA);
    }

    @Bean
    public Binding bindUsuarioAlocado(Queue usuarioAlocadoQueue, TopicExchange tarefasExchange) {
        return BindingBuilder.bind(usuarioAlocadoQueue).to(tarefasExchange).with(RabbitConstants.RK_USUARIO_ALOCADO);
    }

    @Bean
    public Binding bindTarefaVencida(Queue tarefaVencidaQueue, TopicExchange tarefasExchange) {
        return BindingBuilder.bind(tarefaVencidaQueue).to(tarefasExchange).with(RabbitConstants.RK_TAREFA_VENCIDA);
    }

    @Bean
    public Binding bindLembreteTarefa(Queue lembreteTarefaQueue, TopicExchange tarefasExchange) {
        return BindingBuilder.bind(lembreteTarefaQueue).to(tarefasExchange).with(RabbitConstants.RK_LEMBRETE_TAREFA);
    }

    @Bean
    public Binding bindNotificacaoSolicitada(Queue notificacaoSolicitadaQueue, TopicExchange tarefasExchange) {
        return BindingBuilder.bind(notificacaoSolicitadaQueue).to(tarefasExchange).with(RabbitConstants.RK_NOTIFICACAO_SOLICITADA);
    }

    @Bean
    public MessageConverter jacksonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    private Queue durableWithDlq(String queueName) {
        return QueueBuilder.durable(queueName)
                .withArgument("x-dead-letter-exchange", RabbitConstants.EXCHANGE_DLX)
                .withArgument("x-dead-letter-routing-key", "notificacao.dlq")
                .build();
    }
}
