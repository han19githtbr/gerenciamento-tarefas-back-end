package com.desafio.departamento.controller;

import com.desafio.departamento.model.Departamento;
import com.desafio.departamento.service.DepartamentoService;
import com.desafio.departamento.view.DepartamentoDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/departamentos")
@Tag(name = "Departamentos", description = "CRUD e reordenacao de departamentos")
@RequiredArgsConstructor
public class DepartamentoController {

    private final DepartamentoService departamentoService;

    @PostMapping(value = "/salvarDepartamento", consumes = "application/json", produces = "application/json")
    @Transactional(rollbackFor = Exception.class)
    @Operation(summary = "Criar departamento")
    public DepartamentoDTO salvarDepartamento(@RequestBody Departamento departamento) {
        return departamentoService.salvarDepartamento(departamento);
    }

    @GetMapping(produces = "application/json")
    @Operation(summary = "Listar departamentos com quantidade de pessoas e tarefas")
    public List<DepartamentoDTO> listarDepartamentosComQuantidade() {
        return departamentoService.listarDepartamentosComQuantidade();
    }

    @GetMapping(value = "/getAllDepartamento", produces = "application/json")
    @Operation(summary = "Listar todos os departamentos")
    public List<DepartamentoDTO> getAllDepartamento() {
        return departamentoService.getAllDepartamento();
    }

    @DeleteMapping(value = "/removerDepartamento/{id}", produces = "application/json")
    @Transactional(rollbackFor = Exception.class)
    @Operation(summary = "Remover departamento")
    public DepartamentoDTO removerDepartamento(@PathVariable Long id) {
        return departamentoService.removerDepartamento(id);
    }

    @PutMapping(value = "/alterarDepartamento/{titulo}", consumes = "application/json", produces = "application/json")
    @Transactional(rollbackFor = Exception.class)
    @Operation(summary = "Alterar departamento")
    public DepartamentoDTO alterarDepartamento(
            @PathVariable String titulo,
            @RequestBody Departamento departamento) {
        return departamentoService.alterarDepartamento(titulo, departamento);
    }

    @PutMapping(value = "/salvarDepartamentoOrder", consumes = "application/json", produces = "application/json")
    @Transactional(rollbackFor = Exception.class)
    @Operation(summary = "Salvar ordem dos departamentos")
    public DepartamentoDTO salvarDepartamentoOrder(@RequestBody List<Departamento> departamentoList) {
        return departamentoService.salvarDepartamentoOrder(departamentoList);
    }
}
