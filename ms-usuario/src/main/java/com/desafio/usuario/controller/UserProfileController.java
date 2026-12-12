package com.desafio.usuario.controller;

import com.desafio.usuario.service.PessoaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/usuario")
@Tag(name = "Usuario", description = "Perfil e tarefas do colaborador autenticado")
@PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
@RequiredArgsConstructor
public class UserProfileController {

    private final PessoaService pessoaService;

    @GetMapping("/minhas-tarefas")
    @Operation(summary = "Listar tarefas alocadas ao colaborador autenticado via ms-tarefas")
    public List<Map<String, Object>> getMinhasTarefas(Authentication auth) {
        return pessoaService.getMinhasTarefas(auth.getName());
    }
}
