package com.desafio.departamento.controller;

import com.desafio.common.security.MicroserviceSecurityConfig;
import com.desafio.departamento.model.Departamento;
import com.desafio.departamento.service.DepartamentoService;
import com.desafio.departamento.view.DepartamentoDTO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = DepartamentoController.class)
@Import(MicroserviceSecurityConfig.class)
@WithMockUser(roles = "USER")
class DepartamentoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private DepartamentoService departamentoService;

    @Test
    void shouldSaveNewDepartamento() throws Exception {
        Departamento depto = new Departamento();
        when(departamentoService.salvarDepartamento(any(Departamento.class))).thenReturn(depto.toDTO());

        MvcResult result = mockMvc.perform(post("/departamentos/salvarDepartamento")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":1,\"titulo\":\"TI\",\"ordem_apresentacao\":1}"))
                .andExpect(status().isOk())
                .andReturn();

        DepartamentoDTO response = new ObjectMapper().readValue(
                result.getResponse().getContentAsString(), DepartamentoDTO.class);
        assertThat(response).usingRecursiveComparison().isEqualTo(depto.toDTO());
    }

    @Test
    void shouldListDepartamentosComQuantidade() throws Exception {
        when(departamentoService.listarDepartamentosComQuantidade()).thenReturn(new ArrayList<>());

        MvcResult result = mockMvc.perform(get("/departamentos").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn();

        List<DepartamentoDTO> list = new ObjectMapper().readValue(
                result.getResponse().getContentAsString(),
                new TypeReference<List<DepartamentoDTO>>() {});
        assertThat(list).isEmpty();
    }

    @Test
    void shouldAlterDepartamento() throws Exception {
        Departamento existing = new Departamento();
        when(departamentoService.alterarDepartamento(eq("teste"), any(Departamento.class)))
                .thenReturn(existing.toDTO());

        MvcResult result = mockMvc.perform(put("/departamentos/alterarDepartamento/teste")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":1,\"titulo\":\"novo\",\"ordem_apresentacao\":1}"))
                .andExpect(status().isOk())
                .andReturn();

        DepartamentoDTO response = new ObjectMapper().readValue(
                result.getResponse().getContentAsString(), DepartamentoDTO.class);
        assertThat(response).usingRecursiveComparison().isEqualTo(existing.toDTO());
    }
}
