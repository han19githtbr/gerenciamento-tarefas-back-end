package com.desafio.common.events;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TarefaCriadaEvent implements Serializable {
    private Long tarefaId;
    private String titulo;
    private String departamento;
    private LocalDate prazo;
}
