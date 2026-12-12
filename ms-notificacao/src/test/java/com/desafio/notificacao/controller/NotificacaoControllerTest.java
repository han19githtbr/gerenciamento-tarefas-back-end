package com.desafio.notificacao.controller;

import com.desafio.common.security.MicroserviceSecurityConfig;
import com.desafio.notificacao.model.Notificacao;
import com.desafio.notificacao.service.NotificacaoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {NotificacaoController.class, UserNotificacaoController.class})
@Import(MicroserviceSecurityConfig.class)
@WithMockUser(username = "colab@empresa.com", roles = "USER")
class NotificacaoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private NotificacaoService notificacaoService;

    @Test
    void shouldListPendingNotificationsForAuthenticatedUser() throws Exception {
        Notificacao n = new Notificacao();
        n.setId(1L);
        n.setDestinatarioEmail("colab@empresa.com");
        n.setMensagem("Lembrete de tarefa");

        when(notificacaoService.getNotificacoesPendentes("colab@empresa.com")).thenReturn(List.of(n));

        mockMvc.perform(get("/notificacoes/pendentes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].mensagem").value("Lembrete de tarefa"));
    }

    @Test
    void shouldApproveConclusaoDelegatingTaskFinalization() throws Exception {
        mockMvc.perform(put("/notificacoes/aprovar-conclusao/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tarefaId\":42}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(notificacaoService).aprovarConclusao(10L, 42L);
    }

    @Test
    void shouldRejectInvalidVencimentoOption() throws Exception {
        mockMvc.perform(post("/usuario/notificacao/7/responder-vencimento")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"opcao\":\"C\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").exists());
    }

    @Test
    void shouldNotifyConclusao() throws Exception {
        when(notificacaoService.notificarConclusao(42L, "colab@empresa.com"))
                .thenReturn(Map.of("success", true, "mensagem", "Notificação enviada ao administrador."));

        mockMvc.perform(post("/usuario/tarefa/42/notificar-conclusao"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
