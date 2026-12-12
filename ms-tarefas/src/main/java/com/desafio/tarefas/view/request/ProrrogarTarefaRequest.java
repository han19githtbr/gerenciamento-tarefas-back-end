package com.desafio.tarefas.view.request;

import lombok.Data;

import javax.validation.constraints.NotNull;
import java.time.LocalDate;

@Data
public class ProrrogarTarefaRequest {

    @NotNull(message = "Campo 'novoPrazo' obrigatório.")
    private LocalDate novoPrazo;
}
