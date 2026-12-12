package com.desafio.usuario.controller;

import com.desafio.common.security.MicroserviceSecurityConfig;
import com.desafio.usuario.model.Pessoa;
import com.desafio.usuario.service.PessoaService;
import com.desafio.usuario.view.PessoaDTO;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {PessoaController.class, UserProfileController.class})
@Import(MicroserviceSecurityConfig.class)
@WithMockUser(username = "ana@empresa.com", roles = "USER")
class PessoaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PessoaService pessoaService;

    @Test
    void shouldSavePessoaWithDepartamentoRef() throws Exception {
        PessoaDTO dto = new PessoaDTO();
        dto.setId(1L);
        dto.setNome("Ana");
        dto.setDepartamentoId(10L);
        dto.setDepartamento("TI");
        dto.setSuccess(true);

        when(pessoaService.salvarPessoa(any(Pessoa.class))).thenReturn(dto);

        mockMvc.perform(post("/pessoas/salvarPessoa")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Ana\",\"email\":\"ana@empresa.com\",\"departamento\":{\"id\":10}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Ana"))
                .andExpect(jsonPath("$.departamento").value("TI"))
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void shouldDelegateMinhasTarefas() throws Exception {
        when(pessoaService.getMinhasTarefas("ana@empresa.com"))
                .thenReturn(List.of(Map.of("id", 5, "titulo", "Configurar CI")));

        mockMvc.perform(get("/usuario/minhas-tarefas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].titulo").value("Configurar CI"));
    }
}
