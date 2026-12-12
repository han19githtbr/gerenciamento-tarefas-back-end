package com.desafio.notificacao.controller;

import com.desafio.notificacao.model.Notificacao;
import com.desafio.notificacao.service.NotificacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/notificacoes")
@Tag(name = "Notificações", description = "Consulta e gestão de notificações in-app")
@RequiredArgsConstructor
public class NotificacaoController {

    private final NotificacaoService notificacaoService;

    @GetMapping("/pendentes")
    @Operation(summary = "Listar notificações não lidas do usuário logado")
    public List<Notificacao> getPendentes(Authentication auth) {
        return notificacaoService.getNotificacoesPendentes(auth.getName());
    }

    @PutMapping("/ler/{id}")
    @Operation(summary = "Marcar notificação como lida")
    public void marcarLida(@PathVariable Long id) {
        notificacaoService.marcarComoLida(id);
    }

    @GetMapping("/conclusao-pendentes")
    @Operation(summary = "Listar solicitações de conclusão pendentes")
    public List<Notificacao> getConclusaoPendentes(Authentication auth) {
        return notificacaoService.getNotificacoesConclusaoPendentes(auth.getName());
    }

    @PutMapping("/aprovar-conclusao/{id}")
    @Operation(summary = "Aprovar conclusão antecipada e finalizar tarefa via ms-tarefas")
    public ResponseEntity<?> aprovarConclusao(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body) {
        Long tarefaId = Long.valueOf(body.get("tarefaId").toString());
        notificacaoService.aprovarConclusao(id, tarefaId);
        return ResponseEntity.ok(Map.of("success", true));
    }
}
