package com.desafio.notificacao.controller;

import com.desafio.notificacao.model.PushInscricao;
import com.desafio.notificacao.repository.PushInscricaoRepository;
import com.desafio.notificacao.service.NotificacaoService;
import com.desafio.notificacao.service.WebPushService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/notificacoes/push")
@Tag(name = "Push", description = "Inscricao de dispositivos (PWA) para alertas push")
@RequiredArgsConstructor
public class PushController {

    /** Servicos de push dos navegadores; evita que o servidor envie requisicoes a hosts arbitrarios. */
    private static final String[] HOSTS_PERMITIDOS = {
            "googleapis.com", "mozilla.com", "mozaws.net", "push.apple.com", "notify.windows.com"
    };

    private final WebPushService webPushService;
    private final PushInscricaoRepository inscricaoRepository;
    private final NotificacaoService notificacaoService;

    @Data
    public static class SubscribeRequest {
        private String endpoint;
        private Keys keys;

        @Data
        public static class Keys {
            private String p256dh;
            private String auth;
        }
    }

    @Data
    public static class UnsubscribeRequest {
        private String endpoint;
    }

    @GetMapping("/public-key")
    @Operation(summary = "Chave publica VAPID usada pelo navegador para assinar o push")
    public Map<String, Object> publicKey() {
        return Map.of("enabled", webPushService.isHabilitado(), "publicKey", webPushService.getPublicKey());
    }

    @PostMapping("/subscribe")
    @Operation(summary = "Registrar (ou atualizar) a inscricao push do dispositivo do usuario logado")
    public ResponseEntity<?> subscribe(
            Authentication auth,
            @RequestBody SubscribeRequest body,
            @RequestHeader(value = "User-Agent", required = false) String userAgent) {
        if (body == null || body.getEndpoint() == null || body.getKeys() == null
                || isBlank(body.getKeys().getP256dh()) || isBlank(body.getKeys().getAuth())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Inscricao push invalida."));
        }
        if (!endpointPermitido(body.getEndpoint())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Servico de push nao suportado."));
        }
        PushInscricao inscricao = inscricaoRepository.findByEndpoint(body.getEndpoint())
                .orElseGet(PushInscricao::new);
        inscricao.setEmail(auth.getName());
        inscricao.setEndpoint(body.getEndpoint());
        inscricao.setP256dh(body.getKeys().getP256dh());
        inscricao.setAuth(body.getKeys().getAuth());
        inscricao.setUserAgent(userAgent != null && userAgent.length() > 255 ? userAgent.substring(0, 255) : userAgent);
        if (inscricao.getDataCriacao() == null) {
            inscricao.setDataCriacao(LocalDateTime.now());
        }
        inscricaoRepository.save(inscricao);
        return ResponseEntity.ok(Map.of("success", true, "enabled", webPushService.isHabilitado()));
    }

    @PostMapping("/unsubscribe")
    @Operation(summary = "Remover a inscricao push do dispositivo")
    public ResponseEntity<?> unsubscribe(Authentication auth, @RequestBody UnsubscribeRequest body) {
        if (body != null && body.getEndpoint() != null) {
            inscricaoRepository.findByEndpoint(body.getEndpoint())
                    .filter(i -> auth.getName().equals(i.getEmail()))
                    .ifPresent(inscricaoRepository::delete);
        }
        return ResponseEntity.ok(Map.of("success", true));
    }

    @PostMapping("/test")
    @Operation(summary = "Enviar um push de teste aos dispositivos do usuario logado")
    public Map<String, Object> test(Authentication auth) {
        int enviados = webPushService.enviar(
                auth.getName(),
                "Alerta de teste",
                "Se você está vendo isto, os alertas de prazo estão funcionando neste dispositivo.",
                null,
                notificacaoService.contarLembretesPendentes(auth.getName()));
        return Map.of("enabled", webPushService.isHabilitado(), "enviados", enviados);
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private static boolean endpointPermitido(String endpoint) {
        try {
            URI uri = URI.create(endpoint);
            String host = uri.getHost();
            if (!"https".equalsIgnoreCase(uri.getScheme()) || host == null || endpoint.length() > 1000) {
                return false;
            }
            String h = host.toLowerCase(Locale.ROOT);
            for (String permitido : HOSTS_PERMITIDOS) {
                if (h.equals(permitido) || h.endsWith("." + permitido)) {
                    return true;
                }
            }
            return false;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
