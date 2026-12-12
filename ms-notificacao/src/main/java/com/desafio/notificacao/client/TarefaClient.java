package com.desafio.notificacao.client;

import lombok.Data;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;

@FeignClient(name = "ms-tarefas", url = "${ms.tarefas.url:http://localhost:8081}", fallback = TarefaClient.TarefaClientFallback.class)
public interface TarefaClient {

    @GetMapping("/internal/tarefas/{id}")
    TarefaResumo findById(@PathVariable("id") Long id);

    @PutMapping("/internal/tarefas/{id}/finalizar")
    TarefaResumo finalizar(@PathVariable("id") Long id);

    @Data
    class TarefaResumo {
        private Long id;
        private String titulo;
        private boolean finalizado;
    }

    @Component
    class TarefaClientFallback implements TarefaClient {
        @Override
        public TarefaResumo findById(Long id) {
            return null;
        }

        @Override
        public TarefaResumo finalizar(Long id) {
            return null;
        }
    }
}
