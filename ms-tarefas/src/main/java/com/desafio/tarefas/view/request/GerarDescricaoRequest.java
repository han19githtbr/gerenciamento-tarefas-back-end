package com.desafio.tarefas.view.request;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
public class GerarDescricaoRequest {

    @NotBlank(message = "O campo 'titulo' é obrigatório.")
    @Size(max = 255, message = "O título deve ter no máximo 255 caracteres.")
    private String titulo;

    @Size(max = 255, message = "O departamento deve ter no máximo 255 caracteres.")
    private String departamento = "";

    /** Opcional: descricao ja escrita pelo usuario; quando enviada, a IA a aprimora em vez de criar do zero. */
    @Size(max = 1000, message = "A descrição deve ter no máximo 1000 caracteres.")
    private String descricaoAtual = "";
}
