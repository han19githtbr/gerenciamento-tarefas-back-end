package com.desafio.tarefas.repository;

import com.desafio.tarefas.model.Mensagem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MensagemRepository extends JpaRepository<Mensagem, Long> {

    List<Mensagem> findByTarefaId(Long tarefaId);

    List<Mensagem> findByRespondidaFalse();

    List<Mensagem> findByRespondidaFalseOrAdminEmailEquals(String iaEmail);
}
