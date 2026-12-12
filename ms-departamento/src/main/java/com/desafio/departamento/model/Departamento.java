package com.desafio.departamento.model;

import com.desafio.departamento.view.DepartamentoDTO;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;

@Data
@NoArgsConstructor
@Entity
@Table(name = "departamento")
public class Departamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String titulo;

    @Column(name = "ordem_apresentacao")
    private Long ordem_apresentacao;

    public DepartamentoDTO toDTO() {
        DepartamentoDTO dto = new DepartamentoDTO();
        dto.setId(this.id);
        dto.setTitulo(this.titulo);
        dto.setOrdem_apresentacao(this.ordem_apresentacao);
        return dto;
    }
}
