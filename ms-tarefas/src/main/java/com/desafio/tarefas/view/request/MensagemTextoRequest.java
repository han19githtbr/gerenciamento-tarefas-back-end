package com.desafio.tarefas.view.request;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
public class MensagemTextoRequest {

    @NotBlank(message = "O campo 'texto' é obrigatório.")
    @Size(max = 2000, message = "A mensagem deve ter no máximo 2000 caracteres.")
    private String texto;
}
