package com.desafio.tarefas.view.request;

import lombok.Data;

import javax.validation.constraints.NotBlank;

@Data
public class ResponderMensagemIaRequest {

    private String titulo = "";
    private String descricao = "";
    private String prazo = "";
    private String departamento = "";
    private String status = "";

    @NotBlank(message = "O campo 'mensagem' é obrigatório.")
    private String mensagem;

    private String historico = "";
    private String equipe = "";
}
