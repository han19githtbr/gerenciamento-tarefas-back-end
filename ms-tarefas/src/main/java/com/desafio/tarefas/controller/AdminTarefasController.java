package com.desafio.tarefas.controller;

import com.desafio.tarefas.model.Mensagem;
import com.desafio.tarefas.repository.MensagemRepository;
import com.desafio.tarefas.service.TarefaService;
import com.desafio.tarefas.view.TarefaDTO;
import com.desafio.tarefas.view.request.EditarTarefaAdminRequest;
import com.desafio.tarefas.view.request.ProrrogarTarefaRequest;
import com.desafio.tarefas.view.request.ResponderMensagemAdminRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin")
@Tag(name = "Administração de Tarefas", description = "Endpoints exclusivos do perfil ROLE_ADMIN no dominio de tarefas")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminTarefasController {

    private final TarefaService tarefaService;
    private final MensagemRepository mensagemRepository;

    @PutMapping("/mensagem/{mensagemId}/responder")
    @Operation(summary = "Responder mensagem de colaborador")
    public ResponseEntity<?> responderMensagem(
            @PathVariable Long mensagemId,
            @Valid @RequestBody ResponderMensagemAdminRequest body,
            Authentication auth) {
        return ResponseEntity.ok(tarefaService.responderMensagem(mensagemId, auth.getName(), body.getResposta()));
    }

    @GetMapping("/tarefas/vencidas")
    public List<TarefaDTO> getTarefasVencidas() {
        return tarefaService.listarVencidas();
    }

    @GetMapping("/mensagens/pendentes")
    public List<Map<String, Object>> getMensagensPendentes() {
        List<Mensagem> mensagens = mensagemRepository.findByRespondidaFalse();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Mensagem m : mensagens) {
            Map<String, Object> dto = new LinkedHashMap<>();
            dto.put("id", m.getId());
            dto.put("remetenteEmail", m.getRemetenteEmail());
            dto.put("texto", m.getTexto());
            dto.put("dataCriacao", m.getDataCriacao());
            dto.put("respondida", m.isRespondida());
            dto.put("tarefaId", m.getTarefa() != null ? m.getTarefa().getId() : null);
            dto.put("tarefaTitulo", m.getTarefa() != null ? m.getTarefa().getTitulo() : null);
            result.add(dto);
        }
        return result;
    }

    @DeleteMapping("/mensagem/{mensagemId}")
    public ResponseEntity<?> excluirMensagem(@PathVariable Long mensagemId) {
        if (!mensagemRepository.existsById(mensagemId)) {
            return ResponseEntity.notFound().build();
        }
        mensagemRepository.deleteById(mensagemId);
        return ResponseEntity.ok(Map.of("excluido", true));
    }

    @PutMapping("/tarefa/{tarefaId}/prorrogar")
    @Operation(summary = "Prorrogar prazo de tarefa")
    public ResponseEntity<?> prorrogarTarefa(
            @PathVariable Long tarefaId,
            @Valid @RequestBody ProrrogarTarefaRequest body) {
        return ResponseEntity.ok(tarefaService.prorrogarTarefa(tarefaId, body.getNovoPrazo()));
    }

    @PutMapping("/tarefa/{tarefaId}/editar")
    @Operation(summary = "Editar título, descrição e prazo da tarefa como admin")
    public ResponseEntity<?> editarTarefa(
            @PathVariable Long tarefaId,
            @Valid @RequestBody EditarTarefaAdminRequest body) {
        return ResponseEntity.ok(tarefaService.editarTarefaAdmin(
                tarefaId, body.getTitulo(), body.getDescricao(), body.getPrazo()));
    }

    @PutMapping("/tarefa/{tarefaId}/encerrar")
    public ResponseEntity<?> encerrarTarefa(@PathVariable Long tarefaId) {
        return ResponseEntity.ok(tarefaService.encerrarTarefaVencida(tarefaId));
    }
}
