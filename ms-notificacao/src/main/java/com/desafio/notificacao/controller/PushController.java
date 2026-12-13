package com.desafio.notificacao.controller;

import com.desafio.notificacao.service.WebPushService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/notificacoes/push")
@Tag(name = "Web Push", description = "Inscricao de aparelhos (PWA) para receber alertas com o app fechado")
@RequiredArgsConstructor
public class PushController {

    private final WebPushService webPushService;

    @GetMapping("/public-key")
    @Operation(summary = "Chave publica VAPID usada pelo navegador para se inscrever")
    public Map<String, Object> publicKey() {
        return Map.of("enabled", webPushService.isEnabled(), "publicKey", webPushService.getPublicKey());
    }

    @PostMapping("/subscribe")
    @Operation(summary = "Registrar a inscricao push do aparelho do usuario logado")
    public ResponseEntity<?> subscribe(@RequestBody Map<String, Object> body, Authentication auth) {
        String endpoint = asString(body.get("endpoint"));
        Object keysObj = body.get("keys");
        if (endpoint == null || !(keysObj instanceof Map)) {
            return ResponseEntity.badRequest().body(Map.of("erro", "Inscrição inválida."));
        }
        Map<?, ?> keys = (Map<?, ?>) keysObj;
        String p256dh = asString(keys.get("p256dh"));
        String authKey = asString(keys.get("auth"));
        if (p256dh == null || authKey == null) {
            return ResponseEntity.badRequest().body(Map.of("erro", "Inscrição inválida."));
        }
        webPushService.registrar(auth.getName(), endpoint, p256dh, authKey);
        return ResponseEntity.ok(Map.of("success", true));
    }

    @PostMapping("/unsubscribe")
    @Operation(summary = "Remover a inscricao push do aparelho do usuario logado")
    public ResponseEntity<?> unsubscribe(@RequestBody Map<String, Object> body, Authentication auth) {
        String endpoint = asString(body.get("endpoint"));
        if (endpoint == null) {
            return ResponseEntity.badRequest().body(Map.of("erro", "Endpoint obrigatório."));
        }
        webPushService.remover(auth.getName(), endpoint);
        return ResponseEntity.ok(Map.of("success", true));
    }

    @PostMapping("/test")
    @Operation(summary = "Enviar um push de teste para os aparelhos inscritos do usuario logado")
    public Map<String, Object> test(Authentication auth) {
        int resultado = webPushService.enviarTeste(auth.getName());
        if (resultado < 0) {
            return Map.of("resultado", "DESATIVADO", "dispositivos", 0);
        }
        if (resultado == 0) {
            return Map.of("resultado", "SEM_DISPOSITIVO", "dispositivos", 0);
        }
        return Map.of("resultado", "ENVIADO", "dispositivos", resultado);
    }

    private static String asString(Object o) {
        return o instanceof String && !((String) o).isBlank() ? (String) o : null;
    }
}
