package com.desafio.departamento.view;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@JsonInclude
public class DepartamentoDTO {

    private Long id;
    private String titulo;
    private Long ordem_apresentacao;
    private String mensagem;
    private Boolean success;
    private Integer quantidadePessoas;
    private Integer quantidadeTarefas;
}
