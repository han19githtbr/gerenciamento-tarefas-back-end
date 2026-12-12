package com.desafio.controllers;

import com.desafio.service.AnthropicService;
import com.desafio.service.AnthropicService.PrazoSugerido;
import com.desafio.view.request.GerarDescricaoRequest;
import com.desafio.view.request.ResponderMensagemIaRequest;
import com.desafio.view.request.SugerirPrazoRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.time.LocalDate;
import java.util.Map;

/**
 * Controller que expõe os três endpoints de IA para o front-end Angular.
 *
 * Rotas:
 * POST /ia/sugerir-prazo → Feature 2: retorna dias, complexidade e
 * justificativa sugeridos
 * POST /ia/gerar-descricao → Feature 3: retorna descrição gerada + flag
 * indicando se a IA de fato gerou o conteúdo
 * POST /ia/responder-mensagem → Feature 1: resposta contextual (usada
 * internamente)
 *
 * Obs.: a Feature 1 também é disparada automaticamente pelo TarefaService
 * ao salvar uma mensagem, já enriquecida com histórico da conversa e equipe
 * alocada. Este endpoint é exposto opcionalmente para testes manuais, sem
 * esse enriquecimento automático.
 */
@RestController
@RequestMapping("/ia")
@Tag(name = "Inteligência Artificial", description = "Endpoints de apoio com Anthropic Claude")
@RequiredArgsConstructor
public class AiController {

    private final AnthropicService anthropicService;

    // ─── Feature 2: Sugestão de prazo (com complexidade) ─────────────────────

    /**
     * Recebe título, descrição e departamento de uma tarefa e retorna dias,
     * complexidade e justificativa sugeridos pela IA para o prazo.
     */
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

    // ─── Feature 3: Geração de descrição (contextual) ────────────────────────

    /**
     * Recebe o título e o departamento de uma tarefa e retorna uma descrição
     * gerada pela IA, contextualizada pelo domínio do departamento.
     */
    @PostMapping("/gerar-descricao")
    @Operation(summary = "Gerar descrição contextual com IA")
    public ResponseEntity<?> gerarDescricao(@Valid @RequestBody GerarDescricaoRequest body) {
        String titulo = body.getTitulo().trim();
        String departamento = body.getDepartamento() != null ? body.getDepartamento().trim() : "";

        String descricao = anthropicService.gerarDescricao(titulo, departamento);
        boolean gerado = descricao != null && !descricao.isBlank();

        return ResponseEntity.ok(Map.of(
                "descricao", gerado ? descricao
                        : "Não foi possível gerar uma descrição no momento. "
                                + "Tente novamente ou escreva manualmente.",
                "gerado", gerado));
    }

    // ─── Feature 1: Resposta a mensagem (endpoint avulso para testes) ─────────

    /**
     * Endpoint auxiliar para testar a geração de resposta a mensagens sem o
     * enriquecimento automático de histórico/equipe feito pelo TarefaService.
     */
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
