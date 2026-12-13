package com.desafio.tarefas.controller;

import com.desafio.common.security.MicroserviceSecurityConfig;
import com.desafio.common.web.GlobalExceptionHandler;
import com.desafio.tarefas.service.AnthropicService;
import com.desafio.tarefas.service.AnthropicService.PrazoSugerido;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AiController.class)
@Import({MicroserviceSecurityConfig.class, GlobalExceptionHandler.class})
@WithMockUser(roles = "USER")
class AiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AnthropicService anthropicService;

    @Test
    void sugerirPrazoRejectsBlankTituloWithValidationDetails() throws Exception {
        mockMvc.perform(post("/ia/sugerir-prazo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"   \",\"descricao\":\"Teste\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").value("O campo 'titulo' é obrigatório."))
                .andExpect(jsonPath("$.campos.titulo").exists());
    }

    @Test
    void sugerirPrazoReturnsStructuredEstimate() throws Exception {
        when(anthropicService.sugerirPrazoDetalhado("Implementar cache", "Adicionar Caffeine", "Tecnologia"))
                .thenReturn(new PrazoSugerido(5, "Média", "Implementação isolada com testes."));

        mockMvc.perform(post("/ia/sugerir-prazo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Implementar cache\",\"descricao\":\"Adicionar Caffeine\",\"departamento\":\"Tecnologia\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.diasSugeridos").value(5))
                .andExpect(jsonPath("$.complexidade").value("Média"))
                .andExpect(jsonPath("$.justificativa").value("Implementação isolada com testes."))
                .andExpect(jsonPath("$.prazoSugerido").isNotEmpty());
    }

    @Test
    void sugerirPrazoExpoeDiasUteisHorasEConfianca() throws Exception {
        when(anthropicService.sugerirPrazoDetalhado("Migrar banco", "Migração do PostgreSQL", "Tecnologia"))
                .thenReturn(new PrazoSugerido(8, "Complexa", "Migração com janela de manutenção.", 36, "Alta"));

        mockMvc.perform(post("/ia/sugerir-prazo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Migrar banco\",\"descricao\":\"Migração do PostgreSQL\",\"departamento\":\"Tecnologia\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.diasUteis").value(8))
                .andExpect(jsonPath("$.diasSugeridos").value(8))
                .andExpect(jsonPath("$.horasEstimadas").value(36))
                .andExpect(jsonPath("$.confianca").value("Alta"))
                .andExpect(jsonPath("$.diasCorridos").isNumber());
    }

    @Test
    void gerarDescricaoRepassaDescricaoAtual() throws Exception {
        when(anthropicService.gerarDescricao("Criar relatório", "Financeiro", "mensal"))
                .thenReturn("Objetivo: consolidar os resultados.\nEscopo: coletar dados.\nEntrega: relatório validado.");

        mockMvc.perform(post("/ia/gerar-descricao")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Criar relatório\",\"departamento\":\"Financeiro\",\"descricaoAtual\":\"mensal\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gerado").value(true))
                .andExpect(jsonPath("$.descricao").value(org.hamcrest.Matchers.startsWith("Objetivo:")));
    }
}
