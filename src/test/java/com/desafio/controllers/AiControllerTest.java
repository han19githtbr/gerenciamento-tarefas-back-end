package com.desafio.controllers;

import com.desafio.config.SecurityConfig;
import com.desafio.service.AnthropicService;
import com.desafio.service.AnthropicService.PrazoSugerido;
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
@Import(SecurityConfig.class)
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
    void gerarDescricaoReturnsGeradoFalseWhenAiUnavailable() throws Exception {
        when(anthropicService.gerarDescricao("Configurar CI", "DevOps")).thenReturn(null);

        mockMvc.perform(post("/ia/gerar-descricao")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Configurar CI\",\"departamento\":\"DevOps\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gerado").value(false))
                .andExpect(jsonPath("$.descricao").isNotEmpty());
    }
}
