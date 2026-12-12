package com.desafio.tarefas.view.request;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.time.LocalDate;

@Data
public class EditarTarefaAdminRequest {

    @NotBlank(message = "Campo 'titulo' obrigatório.")
    @Size(max = 255, message = "O título deve ter no máximo 255 caracteres.")
    private String titulo;

    private String descricao;

    private LocalDate prazo;
}
