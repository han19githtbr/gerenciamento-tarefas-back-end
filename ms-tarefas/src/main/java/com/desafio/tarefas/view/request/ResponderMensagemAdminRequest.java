package com.desafio.tarefas.view.request;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
public class ResponderMensagemAdminRequest {

    @NotBlank(message = "O campo 'resposta' é obrigatório.")
    @Size(max = 4000, message = "A resposta deve ter no máximo 4000 caracteres.")
    private String resposta;
}
