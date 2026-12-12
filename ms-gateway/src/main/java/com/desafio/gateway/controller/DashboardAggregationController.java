package com.desafio.gateway.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * BFF (Backend for Frontend) de agregacao do dashboard administrativo.
 * Consulta ms-usuario, ms-departamento e ms-tarefas em paralelo via WebClient,
 * com fallback resiliente caso algum servico esteja temporariamente indisponivel.
 */
@Slf4j
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class DashboardAggregationController {

    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(4);

    private final WebClient.Builder webClientBuilder;

    @Value("${ms.usuario.url:http://localhost:8082}")
    private String msUsuarioUrl;

    @Value("${ms.departamento.url:http://localhost:8083}")
    private String msDepartamentoUrl;

    @Value("${ms.tarefas.url:http://localhost:8081}")
    private String msTarefasUrl;

    @GetMapping("/dashboard")
    public Mono<ResponseEntity<Map<String, Object>>> getDashboardData() {
        WebClient client = webClientBuilder.build();

        Mono<Long> totalPessoasMono = client.get()
                .uri(msUsuarioUrl + "/internal/pessoas/count")
                .retrieve()
                .bodyToMono(Long.class)
                .timeout(REQUEST_TIMEOUT)
                .onErrorResume(ex -> {
                    log.warn("Falha ao consultar totalPessoas em ms-usuario: {}", ex.getMessage());
                    return Mono.just(0L);
                });

        Mono<Long> totalDeptosMono = client.get()
                .uri(msDepartamentoUrl + "/internal/departamentos/count")
                .retrieve()
                .bodyToMono(Long.class)
                .timeout(REQUEST_TIMEOUT)
                .onErrorResume(ex -> {
                    log.warn("Falha ao consultar totalDepartamentos em ms-departamento: {}", ex.getMessage());
                    return Mono.just(0L);
                });

        Mono<Map<String, Long>> statsTarefasMono = client.get()
                .uri(msTarefasUrl + "/internal/tarefas/stats")
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<Map<String, Long>>() {})
                .timeout(REQUEST_TIMEOUT)
                .onErrorResume(ex -> {
                    log.warn("Falha ao consultar stats em ms-tarefas: {}", ex.getMessage());
                    return Mono.just(Map.of(
                            "totalTarefas", 0L,
                            "emAndamento", 0L,
                            "pendentes", 0L,
                            "concluidas", 0L));
                });

        return Mono.zip(totalPessoasMono, totalDeptosMono, statsTarefasMono)
                .map(tuple -> {
                    Map<String, Object> result = new LinkedHashMap<>();
                    Map<String, Long> tarefaStats = tuple.getT3();
                    result.put("totalPessoas", tuple.getT1());
                    result.put("totalTarefas", tarefaStats.getOrDefault("totalTarefas", 0L));
                    result.put("totalDepartamentos", tuple.getT2());
                    result.put("emAndamento", tarefaStats.getOrDefault("emAndamento", 0L));
                    result.put("pendentes", tarefaStats.getOrDefault("pendentes", 0L));
                    result.put("concluidas", tarefaStats.getOrDefault("concluidas", 0L));
                    return ResponseEntity.ok(result);
                });
    }
}
