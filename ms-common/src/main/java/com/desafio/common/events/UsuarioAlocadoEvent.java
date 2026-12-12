package com.desafio.common.events;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UsuarioAlocadoEvent implements Serializable {
    private Long tarefaId;
    private String tarefaTitulo;
    private Long pessoaId;
    private String pessoaNome;
    private String pessoaEmail;
}
