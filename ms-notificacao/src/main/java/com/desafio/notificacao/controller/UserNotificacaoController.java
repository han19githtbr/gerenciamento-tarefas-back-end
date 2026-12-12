package com.desafio.notificacao.controller;

import com.desafio.notificacao.service.NotificacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import javax.persistence.EntityNotFoundException;
import java.util.Map;

@RestController
@RequestMapping("/usuario")
@Tag(name = "Usuário - Notificações", description = "Respostas de prazo vencido e solicitações de conclusão")
@PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
@RequiredArgsConstructor
public class UserNotificacaoController {

    private final NotificacaoService notificacaoService;

    @PostMapping("/notificacao/{notifId}/responder-vencimento")
    @Operation(summary = "Responder notificação de prazo vencido (opção A ou B)")
    public ResponseEntity<?> responderVencimento(
            @PathVariable Long notifId,
            @RequestBody Map<String, String> body,
            Authentication auth) {
        String opcao = body.get("opcao");
        if (opcao == null || (!"A".equals(opcao) && !"B".equals(opcao))) {
            return ResponseEntity.badRequest().body(Map.of("erro", "Opção inválida. Envie 'A' ou 'B'."));
        }
        try {
            return ResponseEntity.ok(notificacaoService.responderVencimento(notifId, auth.getName(), opcao));
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(403).body(Map.of("erro", ex.getMessage()));
        }
    }

    @PostMapping("/tarefa/{tarefaId}/notificar-conclusao")
    @Operation(summary = "Solicitar aprovação de conclusão antecipada da tarefa")
    public ResponseEntity<?> notificarConclusao(
            @PathVariable Long tarefaId,
            Authentication auth) {
        try {
            return ResponseEntity.ok(notificacaoService.notificarConclusao(tarefaId, auth.getName()));
        } catch (EntityNotFoundException ex) {
            return ResponseEntity.status(404).body(Map.of("erro", ex.getMessage()));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("erro", ex.getMessage()));
        }
    }
}
