package com.desafio.common.events;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LembreteTarefaEvent implements Serializable {
    private Long tarefaId;
    private String tarefaTitulo;
    private LocalDate prazo;
    private String pessoaNome;
    private String pessoaEmail;
}
