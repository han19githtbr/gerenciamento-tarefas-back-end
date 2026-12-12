package com.desafio.departamento.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Collections;
import java.util.Map;

@FeignClient(name = "ms-usuario", url = "${ms.usuario.url:http://localhost:8082}", fallback = UsuarioClient.UsuarioClientFallback.class)
public interface UsuarioClient {

    @GetMapping("/internal/pessoas/count-by-departamento")
    Map<Long, Long> countByDepartamento();

    @Component
    class UsuarioClientFallback implements UsuarioClient {
        @Override
        public Map<Long, Long> countByDepartamento() {
            return Collections.emptyMap();
        }
    }
}
