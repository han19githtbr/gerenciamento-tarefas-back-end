package com.desafio.tarefas.controller;

import com.desafio.tarefas.service.TarefaService;
import com.desafio.tarefas.view.TarefaDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/internal/tarefas")
@RequiredArgsConstructor
public class InternalTarefasController {

    private final TarefaService tarefaService;

    @GetMapping("/{id}")
    public ResponseEntity<TarefaDTO> findById(@PathVariable Long id) {
        TarefaDTO dto = tarefaService.findById(id);
        return dto != null ? ResponseEntity.ok(dto) : ResponseEntity.notFound().build();
    }

    @PutMapping("/{id}/finalizar")
    public TarefaDTO finalizar(@PathVariable Long id) {
        return tarefaService.finalizarTarefa(id);
    }

    @GetMapping("/por-pessoa/{pessoaId}")
    public List<TarefaDTO> getTarefasPorPessoa(@PathVariable Long pessoaId) {
        return tarefaService.getTarefasByPessoa(pessoaId);
    }

    @GetMapping("/stats")
    public Map<String, Long> getStats() {
        Map<String, Long> stats = new LinkedHashMap<>();
        stats.put("totalTarefas", tarefaService.count());
        stats.put("emAndamento", tarefaService.contarTarefasEmAndamento());
        stats.put("pendentes", tarefaService.contarPendentes());
        stats.put("concluidas", tarefaService.contarConcluidas());
        return stats;
    }

    @GetMapping("/count-by-departamento")
    public Map<Long, Long> countByDepartamento() {
        return tarefaService.countByDepartamento();
    }

    @GetMapping("/horas-por-pessoa")
    public Map<Long, Long> getHorasPorPessoa() {
        return tarefaService.getHorasPorPessoa();
    }

    @GetMapping("/media-horas")
    public ResponseEntity<Double> getMediaHoras(
            @RequestParam List<Long> pessoaIds,
            @RequestParam String dataCriacao,
            @RequestParam long duracao) {
        LocalDateTime parsed = LocalDateTime.parse(dataCriacao, DateTimeFormatter.ISO_DATE_TIME);
        Double media = tarefaService.calcularMediaHorasPorPeriodo(pessoaIds, parsed, duracao);
        return media != null ? ResponseEntity.ok(media) : ResponseEntity.notFound().build();
    }
}
