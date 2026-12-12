package com.desafio.usuario.service;

import com.desafio.common.events.PessoaAtualizadaEvent;
import com.desafio.common.events.RabbitConstants;
import com.desafio.usuario.client.DepartamentoClient;
import com.desafio.usuario.client.DepartamentoClient.DepartamentoInfo;
import com.desafio.usuario.client.TarefaClient;
import com.desafio.usuario.model.Pessoa;
import com.desafio.usuario.repository.PessoaRepository;
import com.desafio.usuario.view.PessoaDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityNotFoundException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PessoaService {

    private final PessoaRepository pessoaRepository;
    private final DepartamentoClient departamentoClient;
    private final TarefaClient tarefaClient;
    private final ObjectProvider<RabbitTemplate> rabbitTemplateProvider;

    public PessoaDTO salvarPessoa(Pessoa pessoa) {
        PessoaDTO dto = new PessoaDTO();
        Long deptoId = pessoa.resolveDepartamentoId();

        if (pessoa.getNome() == null || pessoa.getNome().isBlank() || deptoId == null) {
            dto.setSuccess(Boolean.FALSE);
            dto.setMensagem("O nome e o departamento não podem ser nulos");
            return dto;
        }

        if (pessoaRepository.checkNomePessoa(pessoa.getNome()) != null) {
            dto.setSuccess(Boolean.FALSE);
            dto.setMensagem("Já existe uma pessoa com esse nome.");
            return dto;
        }

        DepartamentoInfo depto = departamentoClient.findById(deptoId);
        if (depto == null) {
            dto.setSuccess(Boolean.FALSE);
            dto.setMensagem("Esse departamento não existe");
            return dto;
        }

        pessoa.setDepartamentoId(depto.getId());
        pessoa.setDepartamentoTitulo(depto.getTitulo());
        pessoa.setOrdem_apresentacao(nextOrdem());
        pessoaRepository.save(pessoa);

        PessoaDTO result = pessoa.toDTO();
        result.setMensagem("A pessoa " + pessoa.getNome() + " foi salvo(a) com sucesso");
        result.setSuccess(Boolean.TRUE);
        return result;
    }

    public PessoaDTO removerPessoa(Long id) {
        PessoaDTO dto = new PessoaDTO();
        Pessoa pessoa = pessoaRepository.findById(id).orElse(null);
        if (Objects.nonNull(pessoa)) {
            pessoaRepository.delete(pessoa);
            dto.setMensagem("A pessoa foi removida com sucesso");
            dto.setSuccess(Boolean.TRUE);
        } else {
            dto.setMensagem("A pessoa não foi removida");
            dto.setSuccess(Boolean.FALSE);
        }
        return dto;
    }

    public PessoaDTO alterarPessoa(String nome, Pessoa pessoa) {
        PessoaDTO dto = new PessoaDTO();
        Pessoa pessoaModel = pessoaRepository.checkNomePessoa(nome);
        if (Objects.isNull(pessoaModel)) {
            dto.setMensagem("A pessoa não foi editada.");
            dto.setSuccess(Boolean.FALSE);
            return dto;
        }

        if (pessoa.getNome() == null || pessoa.getNome().isBlank()) {
            dto.setSuccess(Boolean.FALSE);
            dto.setMensagem("O campo Nome é obrigatório");
            return dto;
        }

        if (!nome.equals(pessoa.getNome())) {
            Pessoa existente = pessoaRepository.checkNomePessoa(pessoa.getNome());
            if (Objects.nonNull(existente)) {
                dto.setSuccess(Boolean.FALSE);
                dto.setMensagem("Já existe uma pessoa com esse nome.");
                return dto;
            }
        }
        pessoaModel.setNome(pessoa.getNome());
        if (pessoa.getEmail() != null && !pessoa.getEmail().isBlank()) {
            pessoaModel.setEmail(pessoa.getEmail());
        }

        Long novoDeptoId = pessoa.resolveDepartamentoId();
        if (novoDeptoId != null) {
            DepartamentoInfo depto = departamentoClient.findById(novoDeptoId);
            if (depto == null) {
                dto.setSuccess(Boolean.FALSE);
                dto.setMensagem("Esse departamento não existe");
                return dto;
            }
            pessoaModel.setDepartamentoId(depto.getId());
            pessoaModel.setDepartamentoTitulo(depto.getTitulo());
        }

        pessoaRepository.save(pessoaModel);
        publicarPessoaAtualizada(pessoaModel);

        PessoaDTO result = pessoaModel.toDTO();
        result.setMensagem("A pessoa " + pessoaModel.getNome() + " foi salva com sucesso.");
        result.setSuccess(Boolean.TRUE);
        return result;
    }

    @Transactional(readOnly = true)
    public List<PessoaDTO> getAllPessoa() {
        List<Pessoa> pessoas = pessoaRepository.getAllPessoa();
        Map<Long, Long> horasPorPessoa = safeGetHorasPorPessoa();

        return pessoas.stream()
                .map(p -> {
                    PessoaDTO dto = p.toDTO();
                    dto.setTotalHoras(horasPorPessoa.getOrDefault(p.getId(), 0L));
                    return dto;
                })
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<PessoaDTO> getPessoasPorDepartamento(Long departamentoId) {
        return pessoaRepository.findByDepartamentoId(departamentoId).stream()
                .map(Pessoa::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PessoaDTO findById(Long id) {
        return pessoaRepository.findById(id).map(Pessoa::toDTO).orElse(null);
    }

    @Transactional(readOnly = true)
    public PessoaDTO findByEmail(String email) {
        return pessoaRepository.findByEmail(email).map(Pessoa::toDTO).orElse(null);
    }

    @Transactional
    public PessoaDTO atualizarEmail(Long id, String email) {
        Pessoa pessoa = pessoaRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Pessoa não encontrada."));
        pessoa.setEmail(email);
        pessoaRepository.save(pessoa);
        publicarPessoaAtualizada(pessoa);
        return pessoa.toDTO();
    }

    @Transactional(readOnly = true)
    public long count() {
        return pessoaRepository.count();
    }

    @Transactional(readOnly = true)
    public Map<Long, Long> countByDepartamento() {
        Map<Long, Long> map = new HashMap<>();
        for (Object[] row : pessoaRepository.countGroupedByDepartamento()) {
            Long deptoId = (Long) row[0];
            Long count = (Long) row[1];
            map.put(deptoId, count);
        }
        return map;
    }

    public PessoaDTO buscarPorNome(String nome, LocalDateTime dataCriacao, long duracao) {
        PessoaDTO dto = new PessoaDTO();
        List<Pessoa> pessoas = pessoaRepository.findByName(nome);
        if (pessoas.isEmpty()) {
            dto.setMensagem("A pessoa não existe");
            dto.setSuccess(Boolean.FALSE);
            return dto;
        }

        List<Long> pessoaIds = pessoas.stream().map(Pessoa::getId).collect(Collectors.toList());
        Double mediaHoras = tarefaClient.getMediaHorasPorNomeEPeriodo(
                pessoaIds, dataCriacao.format(DateTimeFormatter.ISO_DATE_TIME), duracao);

        if (mediaHoras == null) {
            dto.setMensagem("A tarefa não existe");
            dto.setSuccess(Boolean.FALSE);
            return dto;
        }

        dto.setMensagem("A média de horas gastas por tarefa é: " + mediaHoras);
        dto.setSuccess(Boolean.TRUE);
        return dto;
    }

    public PessoaDTO salvarPessoaOrder(List<Pessoa> pessoaList) {
        PessoaDTO dto = new PessoaDTO();
        try {
            for (Pessoa item : pessoaList) {
                Pessoa pessoa = pessoaRepository.checkNomePessoa(item.getNome());
                if (pessoa != null && !Objects.equals(item.getOrdem_apresentacao(), pessoa.getOrdem_apresentacao())) {
                    pessoa.setOrdem_apresentacao(item.getOrdem_apresentacao());
                    pessoaRepository.save(pessoa);
                }
            }
            dto.setSuccess(Boolean.TRUE);
            dto.setMensagem("A ordem das pessoas foi salva com sucesso.");
            return dto;
        } catch (Exception e) {
            dto.setSuccess(Boolean.FALSE);
            dto.setMensagem("Houve um erro ao salvar a ordem das pessoas.");
            return dto;
        }
    }

    public List<Map<String, Object>> getMinhasTarefas(String email) {
        Pessoa pessoa = pessoaRepository.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException("Usuário não encontrado"));
        return tarefaClient.getTarefasPorPessoa(pessoa.getId());
    }

    @Transactional
    public void sincronizarTituloDepartamento(Long departamentoId, String titulo) {
        int atualizados = pessoaRepository.updateDepartamentoTitulo(departamentoId, titulo);
        log.info("Sincronizado titulo de departamento id={} em {} pessoas", departamentoId, atualizados);
    }

    private Map<Long, Long> safeGetHorasPorPessoa() {
        try {
            Map<Long, Long> result = tarefaClient.getHorasPorPessoa();
            return result != null ? result : Collections.emptyMap();
        } catch (Exception ex) {
            log.warn("Fallback ao consultar horas por pessoa em ms-tarefas: {}", ex.getMessage());
            return Collections.emptyMap();
        }
    }

    private void publicarPessoaAtualizada(Pessoa pessoa) {
        RabbitTemplate rabbitTemplate = rabbitTemplateProvider.getIfAvailable();
        if (rabbitTemplate == null) {
            return;
        }
        try {
            rabbitTemplate.convertAndSend(
                    RabbitConstants.EXCHANGE_TAREFAS,
                    RabbitConstants.RK_PESSOA_ATUALIZADA,
                    new PessoaAtualizadaEvent(
                            pessoa.getId(),
                            pessoa.getNome(),
                            pessoa.getEmail(),
                            pessoa.getDepartamentoId(),
                            pessoa.getDepartamentoTitulo()));
        } catch (Exception ex) {
            log.warn("Nao foi possivel publicar PessoaAtualizadaEvent: {}", ex.getMessage());
        }
    }

    private Long nextOrdem() {
        List<Pessoa> lista = pessoaRepository.ordemApresentacaoDesc();
        if (!lista.isEmpty() && lista.get(0).getOrdem_apresentacao() != null) {
            return lista.get(0).getOrdem_apresentacao() + 1;
        }
        return 1L;
    }
}
