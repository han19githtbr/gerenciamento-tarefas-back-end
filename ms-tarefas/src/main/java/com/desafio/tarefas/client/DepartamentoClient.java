package com.desafio.tarefas.client;

import lombok.Data;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "ms-departamento", url = "${ms.departamento.url:http://localhost:8083}", fallback = DepartamentoClient.DepartamentoClientFallback.class)
public interface DepartamentoClient {

    @GetMapping("/internal/departamentos/{id}")
    DepartamentoInfo findById(@PathVariable("id") Long id);

    @Data
    class DepartamentoInfo {
        private Long id;
        private String titulo;
    }

    @Component
    class DepartamentoClientFallback implements DepartamentoClient {
        @Override
        public DepartamentoInfo findById(Long id) {
            return null;
        }
    }
}
