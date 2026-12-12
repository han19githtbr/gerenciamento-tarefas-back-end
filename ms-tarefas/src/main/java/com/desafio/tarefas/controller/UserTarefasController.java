package com.desafio.tarefas.controller;

import com.desafio.tarefas.model.Mensagem;
import com.desafio.tarefas.repository.MensagemRepository;
import com.desafio.tarefas.service.TarefaService;
import com.desafio.tarefas.view.TarefaDTO;
import com.desafio.tarefas.view.request.MensagemTextoRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import javax.persistence.EntityNotFoundException;
import javax.validation.Valid;
import java.util.Map;

@RestController
@RequestMapping("/usuario")
@Tag(name = "Usuário - Tarefas", description = "Ações do colaborador sobre tarefas e mensagens")
@PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
@RequiredArgsConstructor
public class UserTarefasController {

    private final TarefaService tarefaService;
    private final MensagemRepository mensagemRepository;

    @PostMapping("/tarefa/{id}/mensagem")
    @Operation(summary = "Enviar mensagem direta ao administrador")
    public ResponseEntity<?> enviarMensagem(
            @PathVariable Long id,
            @Valid @RequestBody MensagemTextoRequest body,
            Authentication auth) {
        try {
            return ResponseEntity.ok(tarefaService.enviarMensagemParaAdmin(id, auth.getName(), body.getTexto()));
        } catch (EntityNotFoundException e) {
            return ResponseEntity.status(404).body(Map.of("erro", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("erro", "Erro interno ao enviar mensagem."));
        }
    }

    @PostMapping("/tarefa/{id}/mensagem/ia")
    @Operation(summary = "Enviar dúvida contextual para o assistente de IA")
    public ResponseEntity<?> enviarMensagemParaIa(
            @PathVariable Long id,
            @Valid @RequestBody MensagemTextoRequest body,
            Authentication auth) {
        try {
            return ResponseEntity.ok(tarefaService.enviarMensagemParaIa(id, auth.getName(), body.getTexto()));
        } catch (EntityNotFoundException e) {
            return ResponseEntity.status(404).body(Map.of("erro", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("erro", "Erro interno ao enviar mensagem para IA."));
        }
    }

    @PutMapping("/iniciar-tarefa/{tarefaId}")
    public TarefaDTO iniciarTarefa(@PathVariable Long tarefaId, Authentication auth) {
        return tarefaService.iniciarTarefa(tarefaId, auth.getName());
    }

    @DeleteMapping("/mensagem/{msgId}")
    public ResponseEntity<?> excluirMensagem(@PathVariable Long msgId, Authentication auth) {
        Mensagem mensagem = mensagemRepository.findById(msgId).orElse(null);
        if (mensagem == null) {
            return ResponseEntity.notFound().build();
        }
        if (!mensagem.getRemetenteEmail().equals(auth.getName())) {
            return ResponseEntity.status(403).body(Map.of("erro", "Sem permissão para excluir esta mensagem."));
        }
        mensagemRepository.deleteById(msgId);
        return ResponseEntity.ok(Map.of("excluido", true));
    }
}
