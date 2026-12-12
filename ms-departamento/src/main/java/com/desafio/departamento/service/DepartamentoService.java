package com.desafio.departamento.service;

import com.desafio.common.events.DepartamentoAtualizadoEvent;
import com.desafio.common.events.RabbitConstants;
import com.desafio.departamento.client.TarefaClient;
import com.desafio.departamento.client.UsuarioClient;
import com.desafio.departamento.config.CacheConfig;
import com.desafio.departamento.model.Departamento;
import com.desafio.departamento.repository.DepartamentoRepository;
import com.desafio.departamento.view.DepartamentoDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DepartamentoService {

    private final DepartamentoRepository departamentoRepository;
    private final UsuarioClient usuarioClient;
    private final TarefaClient tarefaClient;
    private final ObjectProvider<RabbitTemplate> rabbitTemplateProvider;

    @Caching(evict = {
            @CacheEvict(value = CacheConfig.CACHE_DEPARTAMENTOS, allEntries = true),
            @CacheEvict(value = CacheConfig.CACHE_DEPARTAMENTOS_QUANTIDADE, allEntries = true)
    })
    public DepartamentoDTO salvarDepartamento(Departamento departamento) {
        DepartamentoDTO dto = new DepartamentoDTO();
        if (departamento.getTitulo() == null || departamento.getTitulo().isBlank()) {
            dto.setSuccess(Boolean.FALSE);
            dto.setMensagem("O título do departamento não pode ser nulo");
            return dto;
        }

        if (departamentoRepository.checkTituloDepartamento(departamento.getTitulo()) != null) {
            dto.setSuccess(Boolean.FALSE);
            dto.setMensagem("Já existe um departamento com esse nome.");
            return dto;
        }

        departamento.setOrdem_apresentacao(nextOrdem());
        departamentoRepository.save(departamento);

        dto.setId(departamento.getId());
        dto.setTitulo(departamento.getTitulo());
        dto.setOrdem_apresentacao(departamento.getOrdem_apresentacao());
        dto.setMensagem(departamento.getTitulo() + " Foi salvo com sucesso");
        dto.setSuccess(Boolean.TRUE);
        return dto;
    }

    @Cacheable(CacheConfig.CACHE_DEPARTAMENTOS)
    @Transactional(readOnly = true)
    public List<DepartamentoDTO> getAllDepartamento() {
        return departamentoRepository.getAllDepartamento().stream()
                .map(Departamento::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public DepartamentoDTO findById(Long id) {
        return departamentoRepository.findById(id)
                .map(Departamento::toDTO)
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public long count() {
        return departamentoRepository.count();
    }

    @Caching(evict = {
            @CacheEvict(value = CacheConfig.CACHE_DEPARTAMENTOS, allEntries = true),
            @CacheEvict(value = CacheConfig.CACHE_DEPARTAMENTOS_QUANTIDADE, allEntries = true)
    })
    public DepartamentoDTO removerDepartamento(Long id) {
        DepartamentoDTO dto = new DepartamentoDTO();
        Departamento departamento = departamentoRepository.findById(id).orElse(null);
        if (Objects.nonNull(departamento)) {
            departamentoRepository.delete(departamento);
            dto.setMensagem("O departamento foi removido com sucesso");
            dto.setSuccess(Boolean.TRUE);
        } else {
            dto.setMensagem("O departamento não foi removido");
            dto.setSuccess(Boolean.FALSE);
        }
        return dto;
    }

    @Caching(evict = {
            @CacheEvict(value = CacheConfig.CACHE_DEPARTAMENTOS, allEntries = true),
            @CacheEvict(value = CacheConfig.CACHE_DEPARTAMENTOS_QUANTIDADE, allEntries = true)
    })
    public DepartamentoDTO alterarDepartamento(String titulo, Departamento departamento) {
        DepartamentoDTO dto = new DepartamentoDTO();
        Departamento departamentoModel = departamentoRepository.checkTituloDepartamento(titulo);
        if (Objects.isNull(departamentoModel)) {
            dto.setMensagem("O departamento não foi alterado.");
            dto.setSuccess(Boolean.FALSE);
            return dto;
        }

        if (departamento.getTitulo() == null || departamento.getTitulo().isBlank()) {
            dto.setSuccess(Boolean.FALSE);
            dto.setMensagem("O campo Titulo é obrigatório");
            return dto;
        }

        if (!titulo.equals(departamento.getTitulo())) {
            Departamento existente = departamentoRepository.checkTituloDepartamento(departamento.getTitulo());
            if (Objects.nonNull(existente)) {
                dto.setSuccess(Boolean.FALSE);
                dto.setMensagem("Já existe um departamento com esse nome.");
                return dto;
            }
        }

        departamentoModel.setTitulo(departamento.getTitulo());
        departamentoRepository.save(departamentoModel);

        publicarDepartamentoAtualizado(departamentoModel);

        dto.setId(departamentoModel.getId());
        dto.setTitulo(departamentoModel.getTitulo());
        dto.setOrdem_apresentacao(departamentoModel.getOrdem_apresentacao());
        dto.setMensagem("O departamento " + departamentoModel.getTitulo() + " foi salvo com sucesso.");
        dto.setSuccess(Boolean.TRUE);
        return dto;
    }

    @Cacheable(CacheConfig.CACHE_DEPARTAMENTOS_QUANTIDADE)
    @Transactional(readOnly = true)
    public List<DepartamentoDTO> listarDepartamentosComQuantidade() {
        List<Departamento> departamentos = departamentoRepository.findAll();
        Map<Long, Long> pessoasPorDepto = safeCountPessoas();
        Map<Long, Long> tarefasPorDepto = safeCountTarefas();

        return departamentos.stream()
                .map(depto -> {
                    DepartamentoDTO dto = depto.toDTO();
                    dto.setQuantidadePessoas(pessoasPorDepto.getOrDefault(depto.getId(), 0L).intValue());
                    dto.setQuantidadeTarefas(tarefasPorDepto.getOrDefault(depto.getId(), 0L).intValue());
                    return dto;
                })
                .collect(Collectors.toList());
    }

    @Caching(evict = {
            @CacheEvict(value = CacheConfig.CACHE_DEPARTAMENTOS, allEntries = true),
            @CacheEvict(value = CacheConfig.CACHE_DEPARTAMENTOS_QUANTIDADE, allEntries = true)
    })
    public DepartamentoDTO salvarDepartamentoOrder(List<Departamento> departamentoList) {
        DepartamentoDTO dto = new DepartamentoDTO();
        try {
            for (Departamento item : departamentoList) {
                Departamento departamento = departamentoRepository.checkTituloDepartamento(item.getTitulo());
                if (departamento != null && !Objects.equals(item.getOrdem_apresentacao(), departamento.getOrdem_apresentacao())) {
                    departamento.setOrdem_apresentacao(item.getOrdem_apresentacao());
                    departamentoRepository.save(departamento);
                }
            }
            dto.setSuccess(Boolean.TRUE);
            dto.setMensagem("A ordem dos departamentos foi salva com sucesso.");
            return dto;
        } catch (Exception e) {
            dto.setSuccess(Boolean.FALSE);
            dto.setMensagem("Houve um erro ao salvar a ordem dos departamentos.");
            return dto;
        }
    }

    private Map<Long, Long> safeCountPessoas() {
        try {
            Map<Long, Long> result = usuarioClient.countByDepartamento();
            return result != null ? result : Collections.emptyMap();
        } catch (Exception ex) {
            log.warn("Fallback ao buscar contagem de pessoas por departamento: {}", ex.getMessage());
            return Collections.emptyMap();
        }
    }

    private Map<Long, Long> safeCountTarefas() {
        try {
            Map<Long, Long> result = tarefaClient.countByDepartamento();
            return result != null ? result : Collections.emptyMap();
        } catch (Exception ex) {
            log.warn("Fallback ao buscar contagem de tarefas por departamento: {}", ex.getMessage());
            return Collections.emptyMap();
        }
    }

    private void publicarDepartamentoAtualizado(Departamento depto) {
        RabbitTemplate rabbitTemplate = rabbitTemplateProvider.getIfAvailable();
        if (rabbitTemplate == null) {
            return;
        }
        try {
            rabbitTemplate.convertAndSend(
                    RabbitConstants.EXCHANGE_TAREFAS,
                    RabbitConstants.RK_DEPARTAMENTO_ATUALIZADO,
                    new DepartamentoAtualizadoEvent(depto.getId(), depto.getTitulo()));
        } catch (Exception ex) {
            log.warn("Nao foi possivel publicar DepartamentoAtualizadoEvent: {}", ex.getMessage());
        }
    }

    private Long nextOrdem() {
        List<Departamento> lista = departamentoRepository.ordemApresentacaoDesc();
        if (!lista.isEmpty() && lista.get(0).getOrdem_apresentacao() != null) {
            return lista.get(0).getOrdem_apresentacao() + 1;
        }
        return 1L;
    }
}
