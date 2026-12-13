package com.desafio.notificacao.repository;

import com.desafio.notificacao.model.Notificacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificacaoRepository extends JpaRepository<Notificacao, Long> {

    List<Notificacao> findByDestinatarioEmailAndLidaFalse(String email);

    long countByDestinatarioEmailAndLidaFalse(String email);
}
