package com.desafio.notificacao.repository;

import com.desafio.notificacao.model.Notificacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface NotificacaoRepository extends JpaRepository<Notificacao, Long> {

    List<Notificacao> findByDestinatarioEmailAndLidaFalse(String email);

    long countByDestinatarioEmailAndLidaFalseAndTipo(String email, String tipo);

    boolean existsByDestinatarioEmailAndTarefaIdAndTipoAndDataCriacaoAfter(
            String email, Long tarefaId, String tipo, LocalDateTime desde);
}
