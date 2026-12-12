package com.desafio.common.events;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PessoaAtualizadaEvent implements Serializable {
    private Long pessoaId;
    private String nome;
    private String email;
    private Long departamentoId;
    private String departamentoTitulo;
}
