package com.desafio.tarefas.service;

import com.desafio.common.events.*;
import com.desafio.tarefas.client.DepartamentoClient;
import com.desafio.tarefas.client.DepartamentoClient.DepartamentoInfo;
import com.desafio.tarefas.client.UsuarioClient;
import com.desafio.tarefas.client.UsuarioClient.PessoaInfo;
import com.desafio.tarefas.model.Mensagem;
import com.desafio.tarefas.model.Tarefa;
import com.desafio.tarefas.model.TarefaAlocacao;
import com.desafio.tarefas.repository.MensagemRepository;
import com.desafio.tarefas.repository.TarefaAlocacaoRepository;
import com.desafio.tarefas.repository.TarefaRepository;
import com.desafio.tarefas.view.TarefaDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityNotFoundException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TarefaService {

    private final TarefaRepository tarefaRepository;
    private final TarefaAlocacaoRepository tarefaAlocacaoRepository;
    private final MensagemRepository mensagemRepository;
    private final DepartamentoClient departamentoClient;
    private final UsuarioClient usuarioClient;
    private final AnthropicService anthropicService;
    private final ObjectProvider<RabbitTemplate> rabbitTemplateProvider;

    public TarefaDTO salvarTarefa(Tarefa tarefa) {
        tarefa.setDataCriacao(LocalDateTime.now());
        TarefaDTO dto = new TarefaDTO();
        Long deptoId = tarefa.resolveDepartamentoId();

        if (tarefa.getTitulo() == null || tarefa.getDescricao() == null || tarefa.getPrazo() == null || deptoId == null) {
            dto.setSuccess(Boolean.FALSE);
            dto.setMensagem("Os campos da tarefa não podem ser nulos");
            return dto;
        }

        DepartamentoInfo departamento = departamentoClient.findById(deptoId);
        if (departamento == null) {
            dto.setSuccess(Boolean.FALSE);
            dto.setMensagem("Esse departamento não existe");
            return dto;
        }

        if (tarefaRepository.existsByTituloIgnoreCase(tarefa.getTitulo())) {
            dto.setSuccess(Boolean.FALSE);
            dto.setMensagem("Já existe uma tarefa com esse nome.");
            return dto;
        }

        tarefa.setDepartamentoId(departamento.getId());
        tarefa.setDepartamentoTitulo(departamento.getTitulo());
        tarefa.setOrdem_apresentacao(nextOrdem());
        tarefaRepository.save(tarefa);

        publicarEvento(RabbitConstants.RK_TAREFA_CRIADA,
                new TarefaCriadaEvent(tarefa.getId(), tarefa.getTitulo(), departamento.getTitulo(), tarefa.getPrazo()));

        TarefaDTO result = tarefa.toDTO();
        result.setMensagem(tarefa.getTitulo() + " Foi salva com sucesso");
        result.setSuccess(Boolean.TRUE);
        return result;
    }

    @Transactional
    public TarefaDTO alocarPessoaNaTarefa(Long tarefaId, Long pessoaId, String emailPessoa) {
        Tarefa tarefa = tarefaRepository.findById(tarefaId)
                .orElseThrow(() -> new EntityNotFoundException("Tarefa não encontrada."));
        PessoaInfo pessoa = usuarioClient.findById(pessoaId);
        if (pessoa == null) {
            throw new EntityNotFoundException("Pessoa não encontrada.");
        }

        TarefaDTO dto = new TarefaDTO();

        if (tarefa.isVencida()) {
            dto.setSuccess(Boolean.FALSE);
            dto.setMensagem("Não é possível alocar pessoas em tarefa com prazo vencido.");
            return dto;
        }
        if (tarefa.isFinalizado()) {
            dto.setSuccess(Boolean.FALSE);
            dto.setMensagem("Não é possível alocar pessoa em tarefa finalizada.");
            return dto;
        }
        if (tarefa.getDepartamentoId() == null || pessoa.getDepartamentoId() == null) {
            dto.setSuccess(Boolean.FALSE);
            dto.setMensagem("Tarefa ou pessoa sem departamento definido.");
            return dto;
        }
        if (!tarefa.getDepartamentoId().equals(pessoa.getDepartamentoId())) {
            dto.setSuccess(Boolean.FALSE);
            dto.setMensagem("A pessoa não pertence ao mesmo departamento da tarefa.");
            return dto;
        }
        if (tarefaAlocacaoRepository.existsByTarefaIdAndPessoaId(tarefaId, pessoaId)) {
            dto.setSuccess(Boolean.FALSE);
            dto.setMensagem("Esta pessoa já está alocada nesta tarefa.");
            return dto;
        }

        String emailEfetivo = (emailPessoa != null && !emailPessoa.isBlank()) ? emailPessoa : pessoa.getEmail();
        if (emailPessoa != null && !emailPessoa.isBlank()) {
            try {
                usuarioClient.atualizarEmail(pessoaId, Map.of("email", emailPessoa));
            } catch (Exception ex) {
                log.warn("Nao foi possivel atualizar email da pessoa {} em ms-usuario: {}", pessoaId, ex.getMessage());
            }
        }

        TarefaAlocacao alocacao = new TarefaAlocacao();
        alocacao.setTarefa(tarefa);
        alocacao.setPessoaId(pessoa.getId());
        alocacao.setPessoaNome(pessoa.getNome());
        alocacao.setPessoaEmail(emailEfetivo);
        tarefaAlocacaoRepository.save(alocacao);

        tarefa.setPessoaId(pessoa.getId());
        tarefa.setPessoaNome(pessoa.getNome());
        tarefa.setPessoaEmail(emailEfetivo);
        tarefa.setEmAndamento(true);
        tarefaRepository.save(tarefa);

        publicarEvento(RabbitConstants.RK_USUARIO_ALOCADO,
                new UsuarioAlocadoEvent(tarefa.getId(), tarefa.getTitulo(), pessoa.getId(), pessoa.getNome(), emailEfetivo));

        TarefaDTO result = montarDTOComPessoasAlocadas(tarefa);
        result.setSuccess(Boolean.TRUE);
        result.setMensagem("A pessoa foi alocada com sucesso");
        return result;
    }

    @Transactional
    public TarefaDTO desalocarPessoa(Long tarefaId, Long pessoaId) {
        TarefaDTO dto = new TarefaDTO();
        if (!tarefaAlocacaoRepository.existsByTarefaIdAndPessoaId(tarefaId, pessoaId)) {
            dto.setSuccess(false);
            dto.setMensagem("Alocação não encontrada.");
            return dto;
        }
        tarefaAlocacaoRepository.deleteByTarefaIdAndPessoaId(tarefaId, pessoaId);

        long restantes = tarefaAlocacaoRepository.countByTarefaId(tarefaId);
        if (restantes == 0) {
            Tarefa tarefa = tarefaRepository.findById(tarefaId)
                    .orElseThrow(() -> new EntityNotFoundException("Tarefa não encontrada."));
            tarefa.setEmAndamento(false);
            tarefa.setPessoaId(null);
            tarefa.setPessoaNome(null);
            tarefa.setPessoaEmail(null);
            tarefaRepository.save(tarefa);
        }

        dto.setSuccess(true);
        dto.setMensagem("Pessoa removida da tarefa com sucesso.");
        return dto;
    }

    @Transactional(readOnly = true)
    public List<TarefaDTO> getAllTarefa() {
        return tarefaRepository.getAllTarefa().stream()
                .map(this::montarDTOComPessoasAlocadas)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Page<TarefaDTO> listarTarefasPaginadas(int page, int size, String sortBy, String direction) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        Sort.Direction sortDirection = "DESC".equalsIgnoreCase(direction) ? Sort.Direction.DESC : Sort.Direction.ASC;
        String safeSortBy = ("prazo".equals(sortBy) || "titulo".equals(sortBy) || "dataCriacao".equals(sortBy))
                ? sortBy
                : "id";
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(sortDirection, safeSortBy));
        return tarefaRepository.findAll(pageable).map(this::montarDTOComPessoasAlocadas);
    }

    public TarefaDTO finalizarTarefa(Long tarefaId) {
        Tarefa tarefa = tarefaRepository.findById(tarefaId)
                .orElseThrow(() -> new EntityNotFoundException("Tarefa não encontrada."));
        TarefaDTO dto = new TarefaDTO();

        if (tarefa.isFinalizado()) {
            dto.setSuccess(Boolean.TRUE);
            dto.setMensagem("A tarefa já foi finalizada anteriormente.");
            return dto;
        }

        tarefa.setFinalizado(true);
        tarefa.setEmAndamento(false);
        tarefa.setDataConclusao(LocalDate.now());
        tarefaRepository.save(tarefa);

        dto.setDuracao(tarefa.getDuracao());
        dto.setFinalizado(true);
        dto.setEmAndamento(false);
        dto.setSuccess(Boolean.TRUE);
        dto.setMensagem("Tarefa finalizada com sucesso.");
        return dto;
    }

    public TarefaDTO removerTarefa(Long id) {
        TarefaDTO dto = new TarefaDTO();
        Tarefa tarefa = tarefaRepository.findById(id).orElse(null);
        if (Objects.nonNull(tarefa)) {
            tarefaRepository.delete(tarefa);
            dto.setMensagem("A tarefa foi removida com sucesso");
            dto.setSuccess(Boolean.TRUE);
        } else {
            dto.setMensagem("A tarefa não foi removida");
            dto.setSuccess(Boolean.FALSE);
        }
        return dto;
    }

    public TarefaDTO alterarTarefa(String titulo, Tarefa tarefa) {
        TarefaDTO dto = new TarefaDTO();
        Tarefa tarefaModel = tarefaRepository.checkTituloTarefa(titulo);
        if (Objects.isNull(tarefaModel)) {
            dto.setMensagem("A tarefa não foi alterada.");
            dto.setSuccess(Boolean.FALSE);
            return dto;
        }

        if (tarefa.getTitulo() == null || tarefa.getTitulo().isBlank()) {
            dto.setSuccess(Boolean.FALSE);
            dto.setMensagem("O campo Titulo é obrigatório");
            return dto;
        }

        if (!titulo.equals(tarefa.getTitulo())) {
            Tarefa existente = tarefaRepository.checkTituloTarefa(tarefa.getTitulo());
            if (Objects.nonNull(existente)) {
                dto.setSuccess(Boolean.FALSE);
                dto.setMensagem("Já existe uma tarefa com esse nome.");
                return dto;
            }
        }

        tarefaModel.setTitulo(tarefa.getTitulo());
        tarefaModel.setDescricao(tarefa.getDescricao());
        tarefaModel.setPrazo(tarefa.getPrazo());

        Long novoDeptoId = tarefa.resolveDepartamentoId();
        if (novoDeptoId != null) {
            DepartamentoInfo depto = departamentoClient.findById(novoDeptoId);
            if (depto != null) {
                tarefaModel.setDepartamentoId(depto.getId());
                tarefaModel.setDepartamentoTitulo(depto.getTitulo());
            }
        }

        tarefaRepository.save(tarefaModel);

        TarefaDTO result = tarefaModel.toDTO();
        result.setMensagem("A tarefa " + tarefaModel.getTitulo() + " foi salva com sucesso.");
        result.setSuccess(Boolean.TRUE);
        return result;
    }

    @Transactional(readOnly = true)
    public List<TarefaDTO> listarTarefasPendentes() {
        Pageable pageable = PageRequest.of(0, 3);
        return tarefaRepository.findTarefasSemAlocacao(pageable).stream()
                .map(t -> {
                    TarefaDTO dto = new TarefaDTO();
                    dto.setId(t.getId());
                    dto.setDescricao(t.getDescricao());
                    dto.setDepartamento(t.getDepartamentoTitulo() != null ? t.getDepartamentoTitulo() : "Sem departamento");
                    dto.setDuracao(t.getDuracao());
                    dto.setPrazo(t.getPrazo());
                    dto.setTitulo(t.getTitulo());
                    return dto;
                })
                .collect(Collectors.toList());
    }

    public TarefaDTO salvarTarefaOrder(List<Tarefa> tarefaList) {
        TarefaDTO dto = new TarefaDTO();
        try {
            for (Tarefa item : tarefaList) {
                Tarefa tarefa = tarefaRepository.checkTituloTarefa(item.getTitulo());
                if (tarefa != null && !Objects.equals(item.getOrdem_apresentacao(), tarefa.getOrdem_apresentacao())) {
                    tarefa.setOrdem_apresentacao(item.getOrdem_apresentacao());
                    tarefaRepository.save(tarefa);
                }
            }
            dto.setSuccess(Boolean.TRUE);
            dto.setMensagem("A ordem das tarefas foi salva com sucesso.");
            return dto;
        } catch (Exception e) {
            dto.setSuccess(Boolean.FALSE);
            dto.setMensagem("Houve um erro ao salvar a ordem das tarefas.");
            return dto;
        }
    }

    @Transactional(readOnly = true)
    public List<TarefaDTO> listarTarefasEmAndamento() {
        return tarefaRepository.findTarefasEmAndamento().stream()
                .map(Tarefa::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public long contarTarefasEmAndamento() {
        return tarefaRepository.countTarefasEmAndamento();
    }

    @Transactional(readOnly = true)
    public long contarVencidas() {
        return tarefaRepository.countVencidas(LocalDate.now());
    }

    @Transactional(readOnly = true)
    public long count() {
        return tarefaRepository.count();
    }

    @Transactional(readOnly = true)
    public long contarPendentes() {
        return tarefaRepository.countPendentes();
    }

    @Transactional(readOnly = true)
    public long contarConcluidas() {
        return tarefaRepository.countConcluidas();
    }

    @Transactional(readOnly = true)
    public List<TarefaDTO> getTarefasByPessoa(Long pessoaId) {
        return tarefaRepository.findByPessoaId(pessoaId).stream()
                .map(this::montarDTOComPessoasAlocadas)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public TarefaDTO findById(Long id) {
        return tarefaRepository.findById(id).map(this::montarDTOComPessoasAlocadas).orElse(null);
    }

    @Transactional(readOnly = true)
    public Map<Long, Long> countByDepartamento() {
        Map<Long, Long> map = new HashMap<>();
        for (Object[] row : tarefaRepository.countGroupedByDepartamento()) {
            map.put((Long) row[0], (Long) row[1]);
        }
        return map;
    }

    @Transactional(readOnly = true)
    public Map<Long, Long> getHorasPorPessoa() {
        Map<Long, Long> map = new HashMap<>();
        for (Tarefa t : tarefaRepository.findAll()) {
            if (t.getPessoaId() != null) {
                map.merge(t.getPessoaId(), t.getDuracao(), Long::sum);
            }
        }
        return map;
    }

    @Transactional(readOnly = true)
    public Double calcularMediaHorasPorPeriodo(List<Long> pessoaIds, LocalDateTime dataCriacao, long duracao) {
        List<Tarefa> tarefas = tarefaRepository.findByPessoaIdInAndDataCriacao(pessoaIds, dataCriacao).stream()
                .filter(t -> t.getDuracao() == duracao)
                .collect(Collectors.toList());
        if (tarefas.isEmpty()) {
            return null;
        }
        return tarefas.stream().mapToLong(Tarefa::getDuracao).average().orElse(0.0);
    }

    public TarefaDTO iniciarTarefa(Long tarefaId, String email) {
        Tarefa tarefa = tarefaRepository.findById(tarefaId)
                .orElseThrow(() -> new EntityNotFoundException("Tarefa não encontrada."));
        PessoaInfo pessoa = usuarioClient.findByEmail(email);
        if (pessoa == null) {
            throw new EntityNotFoundException("Pessoa não encontrada.");
        }

        boolean alocadoNaLista = tarefaAlocacaoRepository.existsByTarefaIdAndPessoaId(tarefaId, pessoa.getId());
        boolean alocadoPrincipal = tarefa.getPessoaId() != null && tarefa.getPessoaId().equals(pessoa.getId());
        if (!alocadoPrincipal && !alocadoNaLista) {
            throw new AccessDeniedException("Você não foi alocado nesta tarefa.");
        }

        tarefa.setEmAndamento(true);
        tarefaRepository.save(tarefa);
        return tarefa.toDTO();
    }

    public Object enviarMensagemParaAdmin(Long tarefaId, String remetenteEmail, String texto) {
        Tarefa tarefa = tarefaRepository.findById(tarefaId)
                .orElseThrow(() -> new EntityNotFoundException("Tarefa nao encontrada."));

        Mensagem mensagem = new Mensagem();
        mensagem.setTarefa(tarefa);
        mensagem.setRemetenteEmail(remetenteEmail);
        mensagem.setTexto(texto);
        mensagem.setDataCriacao(LocalDateTime.now(ZoneOffset.UTC));
        mensagem.setRespondida(false);
        mensagemRepository.save(mensagem);

        publicarEvento(RabbitConstants.RK_NOTIFICACAO_SOLICITADA,
                new NotificacaoSolicitadaEvent(
                        null,
                        tarefaId,
                        "Nova mensagem de " + remetenteEmail + " na tarefa \"" + tarefa.getTitulo() + "\"",
                        null,
                        true,
                        false,
                        null));

        return Map.of(
                "id", mensagem.getId(),
                "tarefaId", tarefaId,
                "remetenteEmail", remetenteEmail,
                "texto", texto,
                "dataCriacao", mensagem.getDataCriacao().toString(),
                "respondida", false,
                "resposta", "",
                "adminEmail", "");
    }

    public Object enviarMensagemParaIa(Long tarefaId, String remetenteEmail, String texto) {
        Tarefa tarefa = tarefaRepository.findById(tarefaId)
                .orElseThrow(() -> new EntityNotFoundException("Tarefa nao encontrada."));

        Mensagem mensagem = new Mensagem();
        mensagem.setTarefa(tarefa);
        mensagem.setRemetenteEmail(remetenteEmail);
        mensagem.setTexto(texto);
        mensagem.setDataCriacao(LocalDateTime.now(ZoneOffset.UTC));
        mensagem.setRespondida(false);
        mensagemRepository.save(mensagem);

        try {
            String departamento = tarefa.getDepartamentoTitulo() != null
                    ? tarefa.getDepartamentoTitulo()
                    : "Sem departamento";

            String status = tarefa.isFinalizado() ? "Finalizada"
                    : tarefa.isEmAndamento() ? "Em Andamento"
                    : "Pendente";

            String prazoStr = tarefa.getPrazo() != null ? tarefa.getPrazo().toString() : "Nao definido";
            String historicoConversa = montarHistoricoConversa(tarefa, mensagem.getId());
            String equipeAlocada = montarEquipeAlocada(tarefa);

            String respostaIA = anthropicService.gerarRespostaParaMensagem(
                    tarefa.getTitulo(),
                    tarefa.getDescricao(),
                    prazoStr,
                    departamento,
                    status,
                    texto,
                    historicoConversa,
                    equipeAlocada);

            mensagem.setResposta(respostaIA);
            mensagem.setAdminEmail("ia-assistente@sistema.com");
            mensagem.setDataResposta(LocalDateTime.now(ZoneOffset.UTC));
            mensagem.setRespondida(true);
            mensagemRepository.save(mensagem);
        } catch (Exception e) {
            log.error("[IA] Erro ao gerar resposta automatica: {}", e.getMessage());
            mensagem.setResposta(
                    "Nao consegui gerar uma resposta da IA neste momento. Tente novamente ou envie a mensagem ao administrador.");
            mensagem.setAdminEmail("ia-assistente@sistema.com");
            mensagem.setDataResposta(LocalDateTime.now(ZoneOffset.UTC));
            mensagem.setRespondida(true);
            mensagemRepository.save(mensagem);
        }

        return Map.of(
                "id", mensagem.getId(),
                "tarefaId", tarefaId,
                "remetenteEmail", remetenteEmail,
                "texto", texto,
                "dataCriacao", mensagem.getDataCriacao().toString(),
                "respondida", mensagem.isRespondida(),
                "resposta", mensagem.getResposta() != null ? mensagem.getResposta() : "",
                "adminEmail", mensagem.getAdminEmail(),
                "iaRespondida", mensagem.getResposta() != null && !mensagem.getResposta().isBlank());
    }

    public Object responderMensagem(Long mensagemId, String adminEmail, String resposta) {
        Mensagem mensagem = mensagemRepository.findById(mensagemId)
                .orElseThrow(() -> new EntityNotFoundException("Mensagem não encontrada."));

        if (mensagem.isRespondida()) {
            throw new IllegalStateException("Esta mensagem já foi respondida.");
        }

        String respostaFinal = resposta;
        if (mensagem.getResposta() != null && !mensagem.getResposta().isBlank()) {
            respostaFinal = mensagem.getResposta() + "\n\nResposta do admin: " + resposta;
        }
        mensagem.setResposta(respostaFinal);
        mensagem.setAdminEmail(adminEmail);
        mensagem.setDataResposta(LocalDateTime.now(ZoneOffset.UTC));
        mensagem.setRespondida(true);
        mensagemRepository.save(mensagem);

        return Map.of(
                "id", mensagem.getId(),
                "tarefaId", mensagem.getTarefa().getId(),
                "remetenteEmail", mensagem.getRemetenteEmail(),
                "texto", mensagem.getTexto(),
                "resposta", resposta,
                "adminEmail", adminEmail,
                "dataResposta", mensagem.getDataResposta().toString(),
                "respondida", true);
    }

    @Transactional
    public Object prorrogarTarefa(Long tarefaId, LocalDate novoPrazo) {
        Tarefa tarefa = tarefaRepository.findById(tarefaId)
                .orElseThrow(() -> new EntityNotFoundException("Tarefa não encontrada."));

        tarefa.setPrazo(novoPrazo);
        tarefa.setNotificacaoVencimentoEnviada(false);
        tarefaRepository.save(tarefa);

        if (tarefa.getAlocacoes() != null) {
            for (TarefaAlocacao al : tarefa.getAlocacoes()) {
                if (al.getPessoaEmail() != null) {
                    publicarEvento(RabbitConstants.RK_NOTIFICACAO_SOLICITADA,
                            new NotificacaoSolicitadaEvent(
                                    al.getPessoaEmail(),
                                    tarefaId,
                                    "✅ Prazo prorrogado! A tarefa \"" + tarefa.getTitulo()
                                            + "\" tem novo prazo: " + novoPrazo,
                                    null,
                                    false,
                                    true,
                                    "Prazo prorrogado: " + tarefa.getTitulo()));
                }
            }
        }

        return Map.of("success", true, "mensagem", "Tarefa prorrogada com sucesso.", "novoPrazo", novoPrazo.toString());
    }

    @Transactional
    public Object encerrarTarefaVencida(Long tarefaId) {
        Tarefa tarefa = tarefaRepository.findById(tarefaId)
                .orElseThrow(() -> new EntityNotFoundException("Tarefa não encontrada."));

        tarefa.setFinalizado(true);
        tarefa.setEmAndamento(false);
        tarefa.setDataConclusao(LocalDate.now());
        tarefa.setPessoaId(null);
        tarefa.setPessoaNome(null);
        tarefa.setPessoaEmail(null);
        tarefaRepository.save(tarefa);

        List<TarefaAlocacao> alocacoes = tarefaAlocacaoRepository.findByTarefaId(tarefaId);
        for (TarefaAlocacao al : alocacoes) {
            if (al.getPessoaEmail() != null) {
                publicarEvento(RabbitConstants.RK_NOTIFICACAO_SOLICITADA,
                        new NotificacaoSolicitadaEvent(
                                al.getPessoaEmail(),
                                tarefaId,
                                "🔴 A tarefa \"" + tarefa.getTitulo()
                                        + "\" foi encerrada pelo administrador. Você foi desalocado(a).",
                                null,
                                false,
                                true,
                                "Tarefa encerrada: " + tarefa.getTitulo()));
            }
        }

        tarefaAlocacaoRepository.deleteAll(alocacoes);
        return Map.of("success", true, "mensagem", "Tarefa encerrada com sucesso.");
    }

    @Transactional
    public Object editarTarefaAdmin(Long tarefaId, String titulo, String descricao, LocalDate prazo) {
        Tarefa tarefa = tarefaRepository.findById(tarefaId)
                .orElseThrow(() -> new EntityNotFoundException("Tarefa não encontrada."));

        if (!tarefa.getTitulo().equalsIgnoreCase(titulo) && tarefaRepository.existsByTituloIgnoreCase(titulo)) {
            return Map.of("success", false, "mensagem", "Já existe uma tarefa com esse título.");
        }

        tarefa.setTitulo(titulo);
        if (descricao != null) {
            tarefa.setDescricao(descricao);
        }
        if (prazo != null) {
            tarefa.setPrazo(prazo);
            tarefa.setNotificacaoVencimentoEnviada(false);
        }
        tarefaRepository.save(tarefa);

        return Map.of("success", true, "mensagem", "Tarefa atualizada com sucesso.",
                "id", tarefa.getId(), "titulo", tarefa.getTitulo());
    }

    @Transactional(readOnly = true)
    public List<TarefaDTO> listarVencidas() {
        return tarefaRepository.findVencidas(LocalDate.now()).stream()
                .map(this::montarDTOComPessoasAlocadas)
                .collect(Collectors.toList());
    }

    @Transactional
    public void sincronizarPessoa(Long pessoaId, String nome, String email) {
        int tarefasAtualizadas = tarefaRepository.updatePessoaInfo(pessoaId, nome, email);
        int alocacoesAtualizadas = tarefaAlocacaoRepository.updatePessoaInfo(pessoaId, nome, email);
        log.info("Sincronizado pessoaId={}: {} tarefas e {} alocacoes", pessoaId, tarefasAtualizadas, alocacoesAtualizadas);
    }

    @Transactional
    public void sincronizarDepartamento(Long departamentoId, String titulo) {
        int atualizadas = tarefaRepository.updateDepartamentoTitulo(departamentoId, titulo);
        log.info("Sincronizado departamentoId={}: {} tarefas", departamentoId, atualizadas);
    }

    private String montarHistoricoConversa(Tarefa tarefa, Long idMensagemAtual) {
        if (tarefa.getMensagens() == null || tarefa.getMensagens().isEmpty()) {
            return "";
        }
        List<Mensagem> elegiveis = tarefa.getMensagens().stream()
                .filter(m -> m.isRespondida() && !Objects.equals(m.getId(), idMensagemAtual))
                .sorted(Comparator.comparing(Mensagem::getDataCriacao))
                .collect(Collectors.toList());

        return elegiveis.stream()
                .skip(Math.max(0, elegiveis.size() - 5))
                .map(m -> "Colaborador: " + m.getTexto() + "\nAssistente: " + m.getResposta())
                .collect(Collectors.joining("\n\n"));
    }

    private String montarEquipeAlocada(Tarefa tarefa) {
        if (tarefa.getAlocacoes() == null || tarefa.getAlocacoes().isEmpty()) {
            return "";
        }
        return tarefa.getAlocacoes().stream()
                .map(TarefaAlocacao::getPessoaNome)
                .filter(Objects::nonNull)
                .collect(Collectors.joining(", "));
    }

    private TarefaDTO montarDTOComPessoasAlocadas(Tarefa tarefa) {
        TarefaDTO dto = tarefa.toDTO();
        List<Map<String, Object>> pessoasAlocadas = tarefaAlocacaoRepository.findByTarefaId(tarefa.getId()).stream()
                .filter(alocacao -> alocacao.getPessoaId() != null)
                .map(alocacao -> {
                    Map<String, Object> pessoaMap = new LinkedHashMap<>();
                    pessoaMap.put("id", alocacao.getPessoaId());
                    pessoaMap.put("nome", alocacao.getPessoaNome());
                    pessoaMap.put("email", alocacao.getPessoaEmail());
                    return pessoaMap;
                })
                .collect(Collectors.toList());
        dto.setPessoasAlocadas(pessoasAlocadas);
        return dto;
    }

    private void publicarEvento(String routingKey, Object payload) {
        RabbitTemplate rabbitTemplate = rabbitTemplateProvider.getIfAvailable();
        if (rabbitTemplate == null) {
            return;
        }
        try {
            rabbitTemplate.convertAndSend(RabbitConstants.EXCHANGE_TAREFAS, routingKey, payload);
        } catch (Exception ex) {
            log.warn("Nao foi possivel publicar evento {}: {}", routingKey, ex.getMessage());
        }
    }

    private Long nextOrdem() {
        List<Tarefa> lista = tarefaRepository.ordemApresentacaoDesc();
        if (!lista.isEmpty() && lista.get(0).getOrdem_apresentacao() != null) {
            return lista.get(0).getOrdem_apresentacao() + 1;
        }
        return 1L;
    }
}
