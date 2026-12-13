package com.desafio.notificacao.repository;

import com.desafio.notificacao.model.PushInscricao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PushInscricaoRepository extends JpaRepository<PushInscricao, Long> {

    List<PushInscricao> findByEmail(String email);

    Optional<PushInscricao> findByEndpoint(String endpoint);

    void deleteByEndpoint(String endpoint);
}
