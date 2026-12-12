package com.desafio.tarefas.repository;

import com.desafio.tarefas.model.TarefaAlocacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TarefaAlocacaoRepository extends JpaRepository<TarefaAlocacao, Long> {

    @Query("SELECT ta FROM TarefaAlocacao ta WHERE ta.tarefa.id = :tarefaId")
    List<TarefaAlocacao> findByTarefaId(@Param("tarefaId") Long tarefaId);

    long countByTarefaId(Long tarefaId);

    boolean existsByTarefaIdAndPessoaId(Long tarefaId, Long pessoaId);

    void deleteByTarefaIdAndPessoaId(Long tarefaId, Long pessoaId);

    @Modifying
    @Query("UPDATE TarefaAlocacao ta SET ta.pessoaNome = :nome, ta.pessoaEmail = :email WHERE ta.pessoaId = :pessoaId")
    int updatePessoaInfo(@Param("pessoaId") Long pessoaId, @Param("nome") String nome, @Param("email") String email);
}
