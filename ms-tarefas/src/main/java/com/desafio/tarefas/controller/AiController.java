package com.desafio.tarefas.controller;

import com.desafio.tarefas.service.AnthropicService;
import com.desafio.tarefas.service.AnthropicService.PrazoSugerido;
import com.desafio.tarefas.view.request.GerarDescricaoRequest;
import com.desafio.tarefas.view.request.ResponderMensagemIaRequest;
import com.desafio.tarefas.view.request.SugerirPrazoRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/ia")
@Tag(name = "Inteligência Artificial", description = "Endpoints de apoio com Anthropic Claude")
@RequiredArgsConstructor
public class AiController {

    private final AnthropicService anthropicService;

    @PostMapping("/sugerir-prazo")
    @Operation(summary = "Sugerir prazo e complexidade com IA")
    public ResponseEntity<?> sugerirPrazo(@Valid @RequestBody SugerirPrazoRequest body) {
        String titulo = body.getTitulo().trim();
        String descricao = body.getDescricao() != null ? body.getDescricao().trim() : "";
        String departamento = body.getDepartamento() != null ? body.getDepartamento().trim() : "";

        PrazoSugerido resultado = anthropicService.sugerirPrazoDetalhado(titulo, descricao, departamento);
        LocalDate prazoSugerido = LocalDate.now().plusDays(resultado.getDias());

        return ResponseEntity.ok(Map.of(
                "diasSugeridos", resultado.getDias(),
                "prazoSugerido", prazoSugerido.toString(),
                "complexidade", resultado.getComplexidade(),
                "justificativa", resultado.getJustificativa()));
    }

    @PostMapping("/gerar-descricao")
    @Operation(summary = "Gerar descrição contextual com IA")
    public ResponseEntity<?> gerarDescricao(@Valid @RequestBody GerarDescricaoRequest body) {
        String titulo = body.getTitulo().trim();
        String departamento = body.getDepartamento() != null ? body.getDepartamento().trim() : "";

        String descricao = anthropicService.gerarDescricao(titulo, departamento);
        boolean gerado = descricao != null && !descricao.isBlank();

        return ResponseEntity.ok(Map.of(
                "descricao", gerado ? descricao
                        : "Não foi possível gerar uma descrição no momento. Tente novamente ou escreva manualmente.",
                "gerado", gerado));
    }

    @PostMapping("/responder-mensagem")
    @Operation(summary = "Testar resposta contextual da IA para dúvida de tarefa")
    public ResponseEntity<?> responderMensagem(@Valid @RequestBody ResponderMensagemIaRequest body) {
        String resposta = anthropicService.gerarRespostaParaMensagem(
                nullToEmpty(body.getTitulo()),
                nullToEmpty(body.getDescricao()),
                nullToEmpty(body.getPrazo()),
                nullToEmpty(body.getDepartamento()),
                nullToEmpty(body.getStatus()),
                body.getMensagem(),
                nullToEmpty(body.getHistorico()),
                nullToEmpty(body.getEquipe()));
        return ResponseEntity.ok(Map.of("resposta", resposta));
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
