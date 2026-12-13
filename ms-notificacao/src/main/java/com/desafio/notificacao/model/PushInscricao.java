package com.desafio.notificacao.model;

import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.time.LocalDateTime;

/** Inscricao Web Push de um navegador/dispositivo (PWA) de um usuario. */
@Data
@NoArgsConstructor
@Entity
@Table(name = "push_inscricao")
public class PushInscricao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false, length = 1000, unique = true)
    private String endpoint;

    @Column(nullable = false)
    private String p256dh;

    @Column(nullable = false)
    private String auth;

    @Column(name = "user_agent")
    private String userAgent;

    @Column(name = "data_criacao")
    private LocalDateTime dataCriacao;
}
