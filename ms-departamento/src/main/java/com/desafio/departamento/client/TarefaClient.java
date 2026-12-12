package com.desafio.departamento.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Collections;
import java.util.Map;

@FeignClient(name = "ms-tarefas", url = "${ms.tarefas.url:http://localhost:8081}", fallback = TarefaClient.TarefaClientFallback.class)
public interface TarefaClient {

    @GetMapping("/internal/tarefas/count-by-departamento")
    Map<Long, Long> countByDepartamento();

    @Component
    class TarefaClientFallback implements TarefaClient {
        @Override
        public Map<Long, Long> countByDepartamento() {
            return Collections.emptyMap();
        }
    }
}
