package com.desafio.common.events;

/**
 * Constantes de exchanges, filas e routing keys RabbitMQ compartilhadas entre os microservicos.
 */
public final class RabbitConstants {

    private RabbitConstants() {
    }

    public static final String EXCHANGE_TAREFAS = "tarefas.exchange";
    public static final String EXCHANGE_DLX = "tarefas.dlx";

    // Filas de notificacao (consumidas pelo ms-notificacao)
    public static final String QUEUE_TAREFA_CRIADA = "notificacao.tarefa-criada";
    public static final String QUEUE_USUARIO_ALOCADO = "notificacao.usuario-alocado";
    public static final String QUEUE_TAREFA_VENCIDA = "notificacao.tarefa-vencida";
    public static final String QUEUE_LEMBRETE_TAREFA = "notificacao.lembrete-tarefa";
    public static final String QUEUE_NOTIFICACAO_SOLICITADA = "notificacao.solicitada";

    // Filas de sincronizacao de dados denormalizados (consumidas por ms-tarefas / ms-usuario)
    public static final String QUEUE_PESSOA_ATUALIZADA_TAREFAS = "tarefas.pessoa-atualizada";
    public static final String QUEUE_DEPARTAMENTO_ATUALIZADO_TAREFAS = "tarefas.departamento-atualizado";
    public static final String QUEUE_DEPARTAMENTO_ATUALIZADO_USUARIO = "usuario.departamento-atualizado";

    // Routing keys
    public static final String RK_TAREFA_CRIADA = "tarefa.criada";
    public static final String RK_USUARIO_ALOCADO = "tarefa.usuario-alocado";
    public static final String RK_TAREFA_VENCIDA = "tarefa.vencida";
    public static final String RK_LEMBRETE_TAREFA = "tarefa.lembrete";
    public static final String RK_NOTIFICACAO_SOLICITADA = "notificacao.solicitada";
    public static final String RK_PESSOA_ATUALIZADA = "pessoa.atualizada";
    public static final String RK_DEPARTAMENTO_ATUALIZADO = "departamento.atualizado";
}
