package com.desafio.usuario.controller;

import com.desafio.usuario.service.PessoaService;
import com.desafio.usuario.view.PessoaDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/internal/pessoas")
@RequiredArgsConstructor
public class InternalPessoaController {

    private final PessoaService pessoaService;

    @GetMapping("/{id}")
    public ResponseEntity<PessoaDTO> findById(@PathVariable Long id) {
        PessoaDTO dto = pessoaService.findById(id);
        return dto != null ? ResponseEntity.ok(dto) : ResponseEntity.notFound().build();
    }

    @GetMapping("/by-email")
    public ResponseEntity<PessoaDTO> findByEmail(@RequestParam String email) {
        PessoaDTO dto = pessoaService.findByEmail(email);
        return dto != null ? ResponseEntity.ok(dto) : ResponseEntity.notFound().build();
    }

    @PutMapping("/{id}/email")
    public ResponseEntity<PessoaDTO> atualizarEmail(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        String email = body.get("email");
        return ResponseEntity.ok(pessoaService.atualizarEmail(id, email));
    }

    @GetMapping("/count")
    public long count() {
        return pessoaService.count();
    }

    @GetMapping("/count-by-departamento")
    public Map<Long, Long> countByDepartamento() {
        return pessoaService.countByDepartamento();
    }
}
