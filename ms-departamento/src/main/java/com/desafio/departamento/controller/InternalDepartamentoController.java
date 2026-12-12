package com.desafio.departamento.controller;

import com.desafio.departamento.service.DepartamentoService;
import com.desafio.departamento.view.DepartamentoDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/departamentos")
@RequiredArgsConstructor
public class InternalDepartamentoController {

    private final DepartamentoService departamentoService;

    @GetMapping("/{id}")
    public ResponseEntity<DepartamentoDTO> findById(@PathVariable Long id) {
        DepartamentoDTO dto = departamentoService.findById(id);
        return dto != null ? ResponseEntity.ok(dto) : ResponseEntity.notFound().build();
    }

    @GetMapping("/count")
    public long count() {
        return departamentoService.count();
    }
}
