package com.desafio.tarefas.model;

import com.desafio.tarefas.view.TarefaDTO;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Data
@NoArgsConstructor
@Entity
@Table(name = "tarefa")
public class Tarefa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String titulo;

    private String descricao;

    private LocalDate prazo;

    @Column(name = "id_departamento")
    private Long departamentoId;

    @Column(name = "departamento_titulo")
    private String departamentoTitulo;

    private boolean finalizado;

    private boolean emAndamento = false;

    @Column(name = "notificacao_vencimento_enviada", columnDefinition = "boolean default false")
    private boolean notificacaoVencimentoEnviada = false;

    /** Prazo para o qual o alerta D-1 da IA foi gerado (se mudar, o alerta e gerado de novo). */
    @JsonIgnore
    @Column(name = "lembrete_prazo")
    private LocalDate lembretePrazo;

    /** Texto do alerta D-1 gerado pela IA. */
    @JsonIgnore
    @Column(name = "lembrete_mensagem", length = 1000)
    private String lembreteMensagem;

    @Column(name = "id_pessoa")
    private Long pessoaId;

    @Column(name = "pessoa_nome")
    private String pessoaNome;

    @Column(name = "pessoa_email")
    private String pessoaEmail;

    @Column(name = "data_criacao")
    private LocalDateTime dataCriacao;

    @Column(name = "data_conclusao")
    private LocalDate dataConclusao;

    @Column(name = "ordem_apresentacao")
    private Long ordem_apresentacao;

    @OneToMany(mappedBy = "tarefa", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JsonManagedReference("tarefa-mensagens")
    private List<Mensagem> mensagens = new ArrayList<>();

    @OneToMany(mappedBy = "tarefa", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<TarefaAlocacao> alocacoes = new ArrayList<>();

    @Transient
    private DepartamentoRef departamento;

    @Transient
    private PessoaRef pessoa;

    public Long resolveDepartamentoId() {
        if (departamentoId != null) {
            return departamentoId;
        }
        return departamento != null ? departamento.getId() : null;
    }

    @Transient
    public long getDuracao() {
        if (dataCriacao == null) {
            return 0;
        }
        return Duration.between(dataCriacao, LocalDateTime.now()).toHours();
    }

    @Transient
    public boolean isVencida() {
        return prazo != null && LocalDate.now().isAfter(prazo) && !finalizado;
    }

    public TarefaDTO toDTO() {
        TarefaDTO dto = new TarefaDTO();
        dto.setId(this.id);
        dto.setTitulo(this.titulo);
        dto.setDescricao(this.descricao);
        dto.setPrazo(this.prazo);
        dto.setDepartamentoId(this.departamentoId);
        dto.setDepartamento(this.departamentoTitulo != null ? this.departamentoTitulo : "Sem departamento");

        if (this.pessoaId != null) {
            dto.setPessoaId(this.pessoaId);
            Map<String, Object> pessoaMap = new LinkedHashMap<>();
            pessoaMap.put("id", this.pessoaId);
            pessoaMap.put("nome", this.pessoaNome);
            pessoaMap.put("email", this.pessoaEmail);
            dto.setPessoa(pessoaMap);
        }

        dto.setFinalizado(this.finalizado);
        dto.setEmAndamento(this.emAndamento);
        dto.setDuracao(this.getDuracao());
        dto.setOrdem_apresentacao(this.ordem_apresentacao);

        if (this.mensagens != null) {
            dto.setMensagens(this.mensagens.stream()
                    .map(m -> {
                        Map<String, Object> msgMap = new LinkedHashMap<>();
                        msgMap.put("id", m.getId());
                        msgMap.put("texto", m.getTexto());
                        msgMap.put("remetenteEmail", m.getRemetenteEmail());
                        msgMap.put("dataCriacao", m.getDataCriacao() != null ? m.getDataCriacao().toString() : null);
                        msgMap.put("respondida", m.isRespondida());
                        msgMap.put("resposta", m.getResposta());
                        msgMap.put("adminEmail", m.getAdminEmail());
                        msgMap.put("respondidaPorIa", "ia-assistente@sistema.com".equals(m.getAdminEmail()));
                        msgMap.put("dataResposta", m.getDataResposta() != null ? m.getDataResposta().toString() : null);
                        return msgMap;
                    })
                    .collect(Collectors.toList()));
        }

        if (this.alocacoes != null && !this.alocacoes.isEmpty()) {
            List<Map<String, Object>> pessoasAlocadas = this.alocacoes.stream()
                    .filter(a -> a.getPessoaId() != null)
                    .map(a -> {
                        Map<String, Object> p = new LinkedHashMap<>();
                        p.put("id", a.getPessoaId());
                        p.put("nome", a.getPessoaNome());
                        p.put("email", a.getPessoaEmail());
                        return p;
                    })
                    .collect(Collectors.toList());
            dto.setPessoasAlocadas(pessoasAlocadas);
        }

        dto.setVencida(this.isVencida());
        return dto;
    }

    @Data
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class DepartamentoRef {
        private Long id;
        private String titulo;
    }

    @Data
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PessoaRef {
        private Long id;
        private String nome;
        private String email;
    }
}
