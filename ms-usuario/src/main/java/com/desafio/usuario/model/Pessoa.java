package com.desafio.usuario.model;

import com.desafio.usuario.view.PessoaDTO;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;

@Data
@NoArgsConstructor
@Entity
@Table(name = "pessoa", indexes = {
        @Index(name = "idx_pessoa_email", columnList = "email"),
        @Index(name = "idx_pessoa_nome", columnList = "nome")
})
public class Pessoa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nome;

    @Column(unique = true)
    private String email;

    @Column(name = "id_departamento")
    private Long departamentoId;

    @Column(name = "departamento_titulo")
    private String departamentoTitulo;

    @Column(name = "ordem_apresentacao")
    private Long ordem_apresentacao;

    @Transient
    private DepartamentoRef departamento;

    public Long resolveDepartamentoId() {
        if (departamentoId != null) {
            return departamentoId;
        }
        return departamento != null ? departamento.getId() : null;
    }

    public PessoaDTO toDTO() {
        PessoaDTO dto = new PessoaDTO();
        dto.setId(this.id);
        dto.setNome(this.nome);
        dto.setEmail(this.email);
        dto.setDepartamentoId(this.departamentoId);
        dto.setDepartamento(this.departamentoTitulo != null ? this.departamentoTitulo : "Sem departamento");
        dto.setOrdem_apresentacao(this.ordem_apresentacao);
        dto.setTotalHoras(0L);
        return dto;
    }

    @Data
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class DepartamentoRef {
        private Long id;
        private String titulo;
    }
}
