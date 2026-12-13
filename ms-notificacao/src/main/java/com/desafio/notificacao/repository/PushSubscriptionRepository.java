package com.desafio.notificacao.repository;

import com.desafio.notificacao.model.PushSubscription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PushSubscriptionRepository extends JpaRepository<PushSubscription, Long> {

    List<PushSubscription> findByEmail(String email);

    Optional<PushSubscription> findByEndpoint(String endpoint);

}
