package com.desafio.tarefas.model;

import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@Entity
@Table(name = "tarefa_alocacao", uniqueConstraints = @UniqueConstraint(columnNames = { "id_tarefa", "id_pessoa" }))
public class TarefaAlocacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_tarefa", nullable = false)
    private Tarefa tarefa;

    @Column(name = "id_pessoa", nullable = false)
    private Long pessoaId;

    @Column(name = "pessoa_nome")
    private String pessoaNome;

    @Column(name = "pessoa_email")
    private String pessoaEmail;

    @Column(name = "data_alocacao")
    private LocalDateTime dataAlocacao = LocalDateTime.now();
}
