package com.desafio.common.events;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NotificacaoSolicitadaEvent implements Serializable {
    private String destinatarioEmail;
    private Long tarefaId;
    private String mensagem;
    private String tipo;
    private boolean paraAdmin;
    private boolean enviarEmail;
    private String assuntoEmail;
}
