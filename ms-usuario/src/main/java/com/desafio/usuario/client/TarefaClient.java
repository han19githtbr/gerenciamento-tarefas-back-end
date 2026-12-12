package com.desafio.usuario.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@FeignClient(name = "ms-tarefas", url = "${ms.tarefas.url:http://localhost:8081}", fallback = TarefaClient.TarefaClientFallback.class)
public interface TarefaClient {

    @GetMapping("/internal/tarefas/por-pessoa/{pessoaId}")
    List<Map<String, Object>> getTarefasPorPessoa(@PathVariable("pessoaId") Long pessoaId);

    @GetMapping("/internal/tarefas/horas-por-pessoa")
    Map<Long, Long> getHorasPorPessoa();

    @GetMapping("/internal/tarefas/media-horas")
    Double getMediaHorasPorNomeEPeriodo(
            @RequestParam("pessoaIds") List<Long> pessoaIds,
            @RequestParam("dataCriacao") String dataCriacao,
            @RequestParam("duracao") long duracao);

    @Component
    class TarefaClientFallback implements TarefaClient {
        @Override
        public List<Map<String, Object>> getTarefasPorPessoa(Long pessoaId) {
            return Collections.emptyList();
        }

        @Override
        public Map<Long, Long> getHorasPorPessoa() {
            return Collections.emptyMap();
        }

        @Override
        public Double getMediaHorasPorNomeEPeriodo(List<Long> pessoaIds, String dataCriacao, long duracao) {
            return null;
        }
    }
}
