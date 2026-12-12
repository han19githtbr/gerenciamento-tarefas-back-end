package com.desafio.tarefas.client;

import lombok.Data;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@FeignClient(name = "ms-usuario", url = "${ms.usuario.url:http://localhost:8082}", fallback = UsuarioClient.UsuarioClientFallback.class)
public interface UsuarioClient {

    @GetMapping("/internal/pessoas/{id}")
    PessoaInfo findById(@PathVariable("id") Long id);

    @GetMapping("/internal/pessoas/by-email")
    PessoaInfo findByEmail(@RequestParam("email") String email);

    @PutMapping("/internal/pessoas/{id}/email")
    PessoaInfo atualizarEmail(@PathVariable("id") Long id, @RequestBody Map<String, String> body);

    @Data
    class PessoaInfo {
        private Long id;
        private String nome;
        private String email;
        private Long departamentoId;
        private String departamento;
    }

    @Component
    class UsuarioClientFallback implements UsuarioClient {
        @Override
        public PessoaInfo findById(Long id) {
            return null;
        }

        @Override
        public PessoaInfo findByEmail(String email) {
            return null;
        }

        @Override
        public PessoaInfo atualizarEmail(Long id, Map<String, String> body) {
            return null;
        }
    }
}
