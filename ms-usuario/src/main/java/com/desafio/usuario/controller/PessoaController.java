package com.desafio.usuario.controller;

import com.desafio.usuario.model.Pessoa;
import com.desafio.usuario.service.PessoaService;
import com.desafio.usuario.view.PessoaDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@RestController
@RequestMapping("/pessoas")
@Tag(name = "Pessoas", description = "CRUD e consultas de colaboradores")
@RequiredArgsConstructor
public class PessoaController {

    private final PessoaService pessoaService;

    @PostMapping("/salvarPessoa")
    @Transactional(rollbackFor = Exception.class)
    @Operation(summary = "Cadastrar pessoa")
    public PessoaDTO salvarPessoa(@RequestBody Pessoa pessoa) {
        return pessoaService.salvarPessoa(pessoa);
    }

    @GetMapping("/getAllPessoa")
    @Operation(summary = "Listar todas as pessoas")
    public List<PessoaDTO> getAllPessoa() {
        return pessoaService.getAllPessoa();
    }

    @DeleteMapping("/removerPessoa/{id}")
    @Transactional(rollbackFor = Exception.class)
    @Operation(summary = "Remover pessoa")
    public PessoaDTO removerPessoa(@PathVariable Long id) {
        return pessoaService.removerPessoa(id);
    }

    @PutMapping("/alterarPessoa/{nome}")
    @Transactional(rollbackFor = Exception.class)
    @Operation(summary = "Alterar pessoa")
    public PessoaDTO alterarPessoa(@PathVariable String nome, @RequestBody Pessoa pessoa) {
        return pessoaService.alterarPessoa(nome, pessoa);
    }

    @GetMapping("/gastos")
    @Operation(summary = "Buscar media de horas por nome e periodo")
    public PessoaDTO buscarPorNome(
            @RequestParam String nome,
            @RequestParam String dataCriacao,
            @RequestParam long duracao) {
        LocalDateTime dataCriacaoConvertida = LocalDateTime.parse(dataCriacao, DateTimeFormatter.ISO_DATE_TIME);
        return pessoaService.buscarPorNome(nome, dataCriacaoConvertida, duracao);
    }

    @GetMapping("/getPessoasDepartamentos/{departamentoId}")
    @Operation(summary = "Listar pessoas por departamento")
    public List<PessoaDTO> getPessoasDepartamentos(@PathVariable Long departamentoId) {
        return pessoaService.getPessoasPorDepartamento(departamentoId);
    }

    @PutMapping("/salvarPessoaOrder")
    @Transactional(rollbackFor = Exception.class)
    @Operation(summary = "Salvar ordem das pessoas")
    public PessoaDTO salvarPessoaOrder(@RequestBody List<Pessoa> pessoaList) {
        return pessoaService.salvarPessoaOrder(pessoaList);
    }
}
