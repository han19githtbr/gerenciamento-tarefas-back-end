package com.desafio.notificacao.service;

import com.desafio.notificacao.model.PushSubscription;
import com.desafio.notificacao.repository.NotificacaoRepository;
import com.desafio.notificacao.repository.PushSubscriptionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import nl.martijndwars.webpush.Notification;
import nl.martijndwars.webpush.PushService;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.security.Security;
import java.util.List;

/**
 * Envia Web Push (VAPID) para os aparelhos inscritos de um usuario. O payload leva o total de
 * notificacoes nao lidas ("badge"), que o service worker do PWA usa para o contador no icone.
 *
 * Desativado (sem erro) quando VAPID_PUBLIC_KEY / VAPID_PRIVATE_KEY nao estao configuradas.
 */
@Slf4j
@Service
public class WebPushService {

    private final PushSubscriptionRepository subscriptionRepository;
    private final NotificacaoRepository notificacaoRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${webpush.public-key:}")
    private String publicKey;

    @Value("${webpush.private-key:}")
    private String privateKey;

    @Value("${webpush.subject:mailto:admin@example.com}")
    private String subject;

    private PushService pushService;

    public WebPushService(PushSubscriptionRepository subscriptionRepository,
                          NotificacaoRepository notificacaoRepository) {
        this.subscriptionRepository = subscriptionRepository;
        this.notificacaoRepository = notificacaoRepository;
    }

    @PostConstruct
    void init() {
        if (publicKey == null || publicKey.isBlank() || privateKey == null || privateKey.isBlank()) {
            log.warn("[WebPush] VAPID_PUBLIC_KEY/VAPID_PRIVATE_KEY nao configuradas: push desativado.");
            return;
        }
        try {
            if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
                Security.addProvider(new BouncyCastleProvider());
            }
            pushService = new PushService(publicKey.trim(), privateKey.trim(), subject);
            log.info("[WebPush] Habilitado.");
        } catch (Exception e) {
            log.error("[WebPush] Chaves VAPID invalidas, push desativado: {}", e.getMessage());
            pushService = null;
        }
    }

    public boolean isEnabled() {
        return pushService != null;
    }

    public String getPublicKey() {
        return publicKey == null ? "" : publicKey.trim();
    }

    @Transactional
    public void registrar(String email, String endpoint, String p256dh, String auth) {
        PushSubscription sub = subscriptionRepository.findByEndpoint(endpoint).orElseGet(PushSubscription::new);
        sub.setEmail(email); // o mesmo aparelho pode trocar de usuario: a inscricao passa a ser do usuario atual
        sub.setEndpoint(endpoint);
        sub.setP256dh(p256dh);
        sub.setAuth(auth);
        subscriptionRepository.save(sub);
    }

    @Transactional
    public void remover(String email, String endpoint) {
        subscriptionRepository.findByEndpoint(endpoint)
                .filter(s -> s.getEmail().equalsIgnoreCase(email))
                .ifPresent(subscriptionRepository::delete);
    }

    /** Best effort: qualquer falha e registrada e nunca propaga (a notificacao in-app ja foi salva). */
    public void notificar(String email, String titulo, String corpo, Long tarefaId, String tipo) {
        if (pushService == null || email == null || email.isBlank()) {
            return;
        }
        try {
            List<PushSubscription> subs = subscriptionRepository.findByEmail(email);
            if (subs.isEmpty()) {
                return;
            }
            long naoLidas = notificacaoRepository.countByDestinatarioEmailAndLidaFalse(email);
            byte[] payload = montarPayload(titulo, corpo, tarefaId, tipo, naoLidas);
            for (PushSubscription sub : subs) {
                enviar(sub, payload);
            }
        } catch (Exception e) {
            log.warn("[WebPush] Falha ao notificar {}: {}", email, e.getMessage());
        }
    }

    /**
     * Envia um push de teste para todos os aparelhos inscritos do usuario.
     * Retorna -1 se o push esta desativado no servidor (sem chaves VAPID), 0 se o usuario nao tem aparelho
     * inscrito, ou a quantidade de aparelhos para os quais o push service aceitou a mensagem.
     */
    public int enviarTeste(String email) {
        if (pushService == null) {
            return -1;
        }
        List<PushSubscription> subs = subscriptionRepository.findByEmail(email);
        if (subs.isEmpty()) {
            return 0;
        }
        long naoLidas = notificacaoRepository.countByDestinatarioEmailAndLidaFalse(email);
        byte[] payload = montarPayload("TaskFlow",
                "Notificação de teste: seus alertas estão funcionando.", null, "TESTE", Math.max(1, naoLidas));
        int aceitos = 0;
        for (PushSubscription sub : subs) {
            if (enviar(sub, payload)) {
                aceitos++;
            }
        }
        return aceitos;
    }

    private byte[] montarPayload(String titulo, String corpo, Long tarefaId, String tipo, long naoLidas) {
        ObjectNode n = objectMapper.createObjectNode();
        n.put("title", titulo);
        n.put("body", corpo == null ? "" : corpo);
        n.put("badge", naoLidas);
        n.put("tipo", tipo == null ? "" : tipo);
        if (tarefaId != null) {
            n.put("tarefaId", tarefaId);
        }
        n.put("url", "/usuario/dashboard");
        return n.toString().getBytes(StandardCharsets.UTF_8);
    }

    private boolean enviar(PushSubscription sub, byte[] payload) {
        try {
            Notification notification = new Notification(
                    sub.getEndpoint(), sub.getP256dh(), sub.getAuth(), payload);
            int status = pushService.send(notification).getStatusLine().getStatusCode();
            if (status == 404 || status == 410) {
                // aparelho desinstalou o app / revogou a permissao
                subscriptionRepository.delete(sub);
                return false;
            } else if (status >= 400) {
                log.warn("[WebPush] Push service respondeu HTTP {} para inscricao {}", status, sub.getId());
                return false;
            }
            return true;
        } catch (Exception e) {
            log.warn("[WebPush] Erro ao enviar para inscricao {}: {}", sub.getId(), e.getMessage());
            return false;
        }
    }
}
