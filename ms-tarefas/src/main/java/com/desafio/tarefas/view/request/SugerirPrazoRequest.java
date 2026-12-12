package com.desafio.tarefas.view.request;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
public class SugerirPrazoRequest {

    @NotBlank(message = "O campo 'titulo' é obrigatório.")
    @Size(max = 255, message = "O título deve ter no máximo 255 caracteres.")
    private String titulo;

    @Size(max = 4000, message = "A descrição deve ter no máximo 4000 caracteres.")
    private String descricao = "";

    @Size(max = 255, message = "O departamento deve ter no máximo 255 caracteres.")
    private String departamento = "";
}
