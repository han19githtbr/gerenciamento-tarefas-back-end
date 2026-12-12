package com.desafio.tarefas.model;

import com.fasterxml.jackson.annotation.JsonBackReference;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@Entity
@Table(name = "mensagem")
public class Mensagem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "id_tarefa")
    @JsonBackReference("tarefa-mensagens")
    private Tarefa tarefa;

    private String remetenteEmail;

    private String texto;

    private String resposta;

    private String adminEmail;

    private LocalDateTime dataCriacao;

    private LocalDateTime dataResposta;

    private boolean respondida;
}
