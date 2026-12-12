package com.desafio.tarefas.controller;

import com.desafio.common.security.MicroserviceSecurityConfig;
import com.desafio.tarefas.service.TarefaService;
import com.desafio.tarefas.view.TarefaDTO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = TarefaController.class)
@Import(MicroserviceSecurityConfig.class)
@WithMockUser(roles = "USER")
class TarefaControllerPaginationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TarefaService tarefaService;

    @Test
    void listarTarefasPaginadasReturnsPagePayload() throws Exception {
        TarefaDTO dto = new TarefaDTO();
        dto.setId(1L);
        dto.setTitulo("Tarefa paginada");

        when(tarefaService.listarTarefasPaginadas(0, 5, "titulo", "DESC"))
                .thenReturn(new PageImpl<>(List.of(dto), PageRequest.of(0, 5), 1));

        mockMvc.perform(get("/tarefas/paginadas")
                        .param("page", "0")
                        .param("size", "5")
                        .param("sortBy", "titulo")
                        .param("direction", "DESC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].titulo").value("Tarefa paginada"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.size").value(5));
    }
}
