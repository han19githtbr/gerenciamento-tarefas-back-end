package com.desafio.notificacao.model;

import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@Entity
@Table(name = "notificacao")
public class Notificacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String destinatarioEmail;

    private Long tarefaId;

    @Column(length = 1000)
    private String mensagem;

    private boolean lida;

    @Column(nullable = true)
    private String tipo;

    private LocalDateTime dataCriacao;
}
