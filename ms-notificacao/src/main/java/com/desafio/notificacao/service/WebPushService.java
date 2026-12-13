package com.desafio.notificacao.service;

import com.desafio.notificacao.model.PushInscricao;
import com.desafio.notificacao.repository.PushInscricaoRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import nl.martijndwars.webpush.Notification;
import nl.martijndwars.webpush.PushService;
import org.apache.http.HttpResponse;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.security.Security;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Envio de Web Push (protocolo VAPID) para os dispositivos/PWAs inscritos de um usuario.
 * Sem chaves VAPID configuradas o recurso fica desativado e nada e enviado.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WebPushService {

    private final PushInscricaoRepository inscricaoRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${push.vapid.public-key:}")
    private String publicKey;

    @Value("${push.vapid.private-key:}")
    private String privateKey;

    @Value("${push.vapid.subject:mailto:admin@example.com}")
    private String subject;

    private PushService pushService;

    @PostConstruct
    void init() {
        if (publicKey == null || publicKey.isBlank() || privateKey == null || privateKey.isBlank()) {
            log.warn("[WebPush] VAPID_PUBLIC_KEY/VAPID_PRIVATE_KEY nao configuradas: alertas push desativados.");
            return;
        }
        try {
            if (Security.getProvider("BC") == null) {
                Security.addProvider(new BouncyCastleProvider());
            }
            pushService = new PushService(publicKey.trim(), privateKey.trim(), subject);
            log.info("[WebPush] Alertas push ativados.");
        } catch (Exception e) {
            log.error("[WebPush] Falha ao iniciar o servico de push: {}", e.getMessage());
            pushService = null;
        }
    }

    public boolean isHabilitado() {
        return pushService != null;
    }

    public String getPublicKey() {
        return publicKey == null ? "" : publicKey.trim();
    }

    /**
     * Envia um push a todos os dispositivos do usuario.
     *
     * @param badge numero a exibir no icone do app (lembretes pendentes)
     * @return quantidade de dispositivos que receberam o push
     */
    public int enviar(String email, String titulo, String corpo, Long tarefaId, long badge) {
        if (pushService == null || email == null || email.isBlank()) {
            return 0;
        }
        List<PushInscricao> inscricoes = inscricaoRepository.findByEmail(email);
        if (inscricoes.isEmpty()) {
            return 0;
        }
        String payload;
        try {
            Map<String, Object> dados = new LinkedHashMap<>();
            dados.put("title", titulo);
            dados.put("body", corpo);
            dados.put("tag", tarefaId != null ? "lembrete-" + tarefaId : "alerta-" + System.currentTimeMillis());
            dados.put("tarefaId", tarefaId);
            dados.put("badge", badge);
            dados.put("url", "/");
            payload = objectMapper.writeValueAsString(dados);
        } catch (Exception e) {
            log.error("[WebPush] Falha ao montar payload: {}", e.getMessage());
            return 0;
        }
        int enviados = 0;
        for (PushInscricao inscricao : inscricoes) {
            if (enviarUma(inscricao, payload)) {
                enviados++;
            }
        }
        return enviados;
    }

    private boolean enviarUma(PushInscricao inscricao, String payload) {
        try {
            Notification notification = new Notification(
                    inscricao.getEndpoint(),
                    inscricao.getP256dh(),
                    inscricao.getAuth(),
                    payload.getBytes(StandardCharsets.UTF_8));
            HttpResponse resposta = pushService.send(notification);
            int status = resposta.getStatusLine().getStatusCode();
            if (status == 404 || status == 410) {
                // Inscricao expirada/removida pelo usuario: limpa para nao tentar de novo.
                inscricaoRepository.delete(inscricao);
                log.info("[WebPush] Inscricao {} removida (HTTP {}).", inscricao.getId(), status);
                return false;
            }
            if (status >= 300) {
                log.warn("[WebPush] Push para a inscricao {} retornou HTTP {}.", inscricao.getId(), status);
                return false;
            }
            return true;
        } catch (Exception e) {
            log.warn("[WebPush] Falha ao enviar push para a inscricao {}: {}", inscricao.getId(), e.getMessage());
            return false;
        }
    }
}
