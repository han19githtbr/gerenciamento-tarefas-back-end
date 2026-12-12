package com.desafio.tarefas.controller;

import com.desafio.tarefas.model.Tarefa;
import com.desafio.tarefas.service.TarefaService;
import com.desafio.tarefas.view.TarefaDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/tarefas")
@Tag(name = "Tarefas", description = "CRUD, alocação múltipla, paginação e status de tarefas")
@RequiredArgsConstructor
public class TarefaController {

    private final TarefaService tarefaService;

    @PostMapping("/salvarTarefa")
    @Transactional(rollbackFor = Exception.class)
    public TarefaDTO salvarTarefa(@RequestBody Tarefa tarefa) {
        return tarefaService.salvarTarefa(tarefa);
    }

    @GetMapping("/getAllTarefa")
    @Operation(summary = "Listar todas as tarefas")
    public List<TarefaDTO> getAllTarefa() {
        return tarefaService.getAllTarefa();
    }

    @GetMapping("/paginadas")
    @Operation(summary = "Listar tarefas com paginação e ordenação")
    public Page<TarefaDTO> listarTarefasPaginadas(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "ASC") String direction) {
        return tarefaService.listarTarefasPaginadas(page, size, sortBy, direction);
    }

    @PutMapping("/alocar/{tarefaId}/{pessoaId}")
    public ResponseEntity<TarefaDTO> alocarPessoaNaTarefa(
            @PathVariable Long tarefaId,
            @PathVariable Long pessoaId,
            @RequestBody(required = false) Map<String, String> body) {
        String emailPessoa = (body != null) ? body.get("emailPessoa") : null;
        return ResponseEntity.ok(tarefaService.alocarPessoaNaTarefa(tarefaId, pessoaId, emailPessoa));
    }

    @PutMapping("/finalizar/{tarefaId}")
    public TarefaDTO finalizarTarefa(@PathVariable Long tarefaId) {
        return tarefaService.finalizarTarefa(tarefaId);
    }

    @DeleteMapping("/removerTarefa/{id}")
    @Transactional(rollbackFor = Exception.class)
    public TarefaDTO removerTarefa(@PathVariable Long id) {
        return tarefaService.removerTarefa(id);
    }

    @GetMapping("/pendentes")
    public List<TarefaDTO> listarTarefasPendentes() {
        return tarefaService.listarTarefasPendentes();
    }

    @PutMapping("/alterarTarefa/{titulo}")
    @Transactional(rollbackFor = Exception.class)
    public TarefaDTO alterarTarefa(@PathVariable String titulo, @RequestBody Tarefa tarefa) {
        return tarefaService.alterarTarefa(titulo, tarefa);
    }

    @PutMapping("/salvarTarefaOrder")
    @Transactional(rollbackFor = Exception.class)
    public TarefaDTO salvarTarefaOrder(@RequestBody List<Tarefa> tarefaList) {
        return tarefaService.salvarTarefaOrder(tarefaList);
    }

    @GetMapping("/emAndamento")
    public List<TarefaDTO> listarTarefasEmAndamento() {
        return tarefaService.listarTarefasEmAndamento();
    }

    @GetMapping("/contagemEmAndamento")
    public Map<String, Long> contagemEmAndamento() {
        return Collections.singletonMap("total", tarefaService.contarTarefasEmAndamento());
    }

    @DeleteMapping("/desalocar/{tarefaId}/{pessoaId}")
    @Transactional
    public ResponseEntity<TarefaDTO> desalocarPessoa(
            @PathVariable Long tarefaId,
            @PathVariable Long pessoaId) {
        return ResponseEntity.ok(tarefaService.desalocarPessoa(tarefaId, pessoaId));
    }

    @GetMapping("/vencidas/count")
    public Map<String, Long> contarVencidas() {
        return Collections.singletonMap("total", tarefaService.contarVencidas());
    }

    @GetMapping("/vencidas")
    public List<TarefaDTO> listarVencidas() {
        return tarefaService.listarVencidas();
    }
}
