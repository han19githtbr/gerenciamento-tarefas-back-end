package com.desafio.usuario.view;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@JsonInclude
public class PessoaDTO {

    private Long id;
    private String nome;
    private String email;
    private String departamento;
    private Long departamentoId;
    private Long ordem_apresentacao;
    private String mensagem;
    private Boolean success;
    private Long totalHoras;
}
