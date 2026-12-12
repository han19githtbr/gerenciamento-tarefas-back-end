package com.desafio.service;

import java.text.ParseException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import lombok.extern.slf4j.Slf4j;

import javax.persistence.EntityNotFoundException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Pageable;

import com.desafio.config.CacheConfig;

import com.desafio.model.Mensagem;
import com.desafio.model.Departamento;
import com.desafio.model.Pessoa;
import com.desafio.model.Tarefa;
import com.desafio.repository.DepartamentoRepository;
import com.desafio.repository.MensagemRepository;
import com.desafio.repository.PessoaRepository;
import com.desafio.repository.TarefaRepository;
import com.desafio.view.DepartamentoDTO;
import com.desafio.view.PessoaDTO;
import com.desafio.view.TarefaDTO;
import com.desafio.service.NotificacaoService;
import com.desafio.model.TarefaAlocacao;
import com.desafio.repository.TarefaAlocacaoRepository;

import lombok.RequiredArgsConstructor;

@Slf4j
@Service
@RequiredArgsConstructor
public class TarefaService {

	private final PessoaRepository pessoaRepository;

	private final TarefaRepository tarefaRepository;

	private final DepartamentoRepository departamentoRepository;

	private final MensagemRepository mensagemRepository;

	private final NotificacaoService notificacaoService;

	private final TarefaAlocacaoRepository tarefaAlocacaoRepository;

	private final AnthropicService anthropicService;

	@CacheEvict(value = CacheConfig.CACHE_DEPARTAMENTOS_QUANTIDADE, allEntries = true)
	public TarefaDTO salvarTarefa(Tarefa tarefa) throws ParseException {

		log.info("Salvando tarefa: " + tarefa.getTitulo());
		log.info(
				"Departamento: " + (tarefa.getDepartamento() != null ? tarefa.getDepartamento().getTitulo() : "NULL"));

		tarefa.setDataCriacao(LocalDateTime.now());
		TarefaDTO tarefaDTO = new TarefaDTO();
		if (tarefa.getTitulo() == null || tarefa.getDescricao() == null || tarefa.getPrazo() == null
				|| tarefa.getDepartamento() == null || tarefa.getDepartamento().getId() == null) {
			tarefaDTO.setSuccess(Boolean.FALSE);
			tarefaDTO.setMensagem("Os campos da tarefa não podem ser nulos");
			return tarefaDTO;
		}

		Departamento departamento = departamentoRepository.findById(tarefa.getDepartamento().getId()).orElse(null);
		if (departamento == null) {
			tarefaDTO.setSuccess(Boolean.FALSE);
			tarefaDTO.setMensagem("Esse departamento nÃ£o existe");
			return tarefaDTO;
		}

		if (tarefaRepository.existsByTituloIgnoreCase(tarefa.getTitulo())) {
			tarefaDTO.setSuccess(Boolean.FALSE);
			tarefaDTO.setMensagem("Já existe uma tarefa com esse nome.");
			return tarefaDTO;
		}

		Long nextOrdem = this.nextOrdem();

		tarefa.setDepartamento(departamento);
		tarefa.setOrdem_apresentacao(nextOrdem);

		tarefaRepository.save(tarefa);
		tarefaDTO.setId(tarefa.getId());
		tarefaDTO.setTitulo(tarefa.getTitulo());
		tarefaDTO.setDescricao(tarefa.getDescricao());
		tarefaDTO.setPrazo(tarefa.getPrazo());

		tarefaDTO.setDepartamento(departamento.getTitulo());
		tarefaDTO.setDepartamentoId(departamento.getId());

		tarefaDTO.setMensagem(tarefa.getTitulo() + " Foi salva com sucesso");

		tarefaDTO.setSuccess(Boolean.TRUE);
		return tarefaDTO;

	}

	private Long nextOrdem() {
		List<Tarefa> tarefaDTO = tarefaRepository.ordemApresentacaoDesc();

		if (!tarefaDTO.isEmpty() && tarefaDTO.get(0).getOrdem_apresentacao() != null) {
			Long maiorNumber = tarefaDTO.get(0).getOrdem_apresentacao();
			return maiorNumber + 1;
		} else {
			return 1L;
		}
	}

	@Transactional
	public TarefaDTO alocarPessoaNaTarefa(Long tarefaId, Long pessoaId, String emailPessoa) {
		log.info("=== INÍCIO MULTI-ALOCAÇÃO ===");

		Tarefa tarefa = tarefaRepository.findById(tarefaId)
				.orElseThrow(() -> new EntityNotFoundException("Tarefa não encontrada."));
		Pessoa pessoa = pessoaRepository.findById(pessoaId)
				.orElseThrow(() -> new EntityNotFoundException("Pessoa não encontrada."));

		TarefaDTO tarefaDTO = new TarefaDTO();

		// Bloqueia tarefa vencida (Feature 4)
		if (tarefa.isVencida()) {
			tarefaDTO.setSuccess(Boolean.FALSE);
			tarefaDTO.setMensagem("Não é possível alocar pessoas em tarefa com prazo vencido.");
			return tarefaDTO;
		}

		if (tarefa.isFinalizado()) {
			tarefaDTO.setSuccess(Boolean.FALSE);
			tarefaDTO.setMensagem("Não é possível alocar pessoa em tarefa finalizada.");
			return tarefaDTO;
		}

		if (tarefa.getDepartamento() == null || pessoa.getDepartamento() == null) {
			tarefaDTO.setSuccess(Boolean.FALSE);
			tarefaDTO.setMensagem("Tarefa ou pessoa sem departamento definido.");
			return tarefaDTO;
		}

		if (!tarefa.getDepartamento().getId().equals(pessoa.getDepartamento().getId())) {
			tarefaDTO.setSuccess(Boolean.FALSE);
			tarefaDTO.setMensagem("A pessoa não pertence ao mesmo departamento da tarefa.");
			return tarefaDTO;
		}

		// Evita duplicata silenciosamente
		if (tarefaAlocacaoRepository.existsByTarefaIdAndPessoaId(tarefaId, pessoaId)) {
			tarefaDTO.setSuccess(Boolean.FALSE);
			tarefaDTO.setMensagem("Esta pessoa já está alocada nesta tarefa.");
			return tarefaDTO;
		}

		// Cria alocação
		TarefaAlocacao alocacao = new TarefaAlocacao();
		alocacao.setTarefa(tarefa);
		alocacao.setPessoa(pessoa);
		tarefaAlocacaoRepository.save(alocacao);

		// Mantém compatibilidade: campo pessoa continua apontando para o último alocado
		tarefa.setPessoa(pessoa);
		tarefa.setEmAndamento(true);

		if (emailPessoa != null && !emailPessoa.isBlank()) {
			pessoa.setEmail(emailPessoa);
			pessoaRepository.save(pessoa);
		}

		tarefaRepository.save(tarefa);

		log.info("SUCESSO: Pessoa {} alocada na tarefa {}", pessoa.getNome(), tarefa.getTitulo());

		TarefaDTO dto = montarDTOComPessoasAlocadas(tarefa);
		dto.setSuccess(Boolean.TRUE);
		dto.setMensagem("A pessoa foi alocada com sucesso");
		return dto;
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

		// Verifica se ainda há pessoas alocadas; se não, marca como não em andamento
		long restantes = tarefaAlocacaoRepository.countByTarefaId(tarefaId);
		if (restantes == 0) {
			Tarefa tarefa = tarefaRepository.findById(tarefaId)
					.orElseThrow(() -> new EntityNotFoundException("Tarefa não encontrada."));
			tarefa.setEmAndamento(false);
			tarefa.setPessoa(null);
			tarefaRepository.save(tarefa);
		}

		dto.setSuccess(true);
		dto.setMensagem("Pessoa removida da tarefa com sucesso.");
		return dto;
	}

	@Transactional(readOnly = true)
	public List<TarefaDTO> getAllTarefa() {
		List<Tarefa> tarefas = tarefaRepository.getAllTarefa();
		List<TarefaDTO> tarefasDTO = new ArrayList<>();

		for (Tarefa tarefa : tarefas) {
			tarefasDTO.add(montarDTOComPessoasAlocadas(tarefa));
		}

		return tarefasDTO;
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
		TarefaDTO tarefaDTO = new TarefaDTO();

		if (tarefa.isFinalizado()) {
			tarefaDTO.setSuccess(Boolean.TRUE);
			tarefaDTO.setMensagem("A tarefa já foi finalizada anteriormente.");
			return tarefaDTO;
		}

		tarefa.setFinalizado(true);
		tarefa.setEmAndamento(false);
		// FIX: salva a data de conclusão para verificação do lembrete "2 dias antes"
		tarefa.setDataConclusao(LocalDate.now());
		tarefaRepository.save(tarefa);

		tarefaDTO.setDuracao(tarefa.getDuracao());
		tarefaDTO.setFinalizado(true);
		tarefaDTO.setEmAndamento(false);
		tarefaDTO.setSuccess(Boolean.TRUE);
		tarefaDTO.setMensagem("Tarefa finalizada com sucesso.");
		return tarefaDTO;
	}

	@CacheEvict(value = CacheConfig.CACHE_DEPARTAMENTOS_QUANTIDADE, allEntries = true)
	public TarefaDTO removerTarefa(Long id) {
		TarefaDTO tarefaDTO = new TarefaDTO();
		Tarefa tarefa = tarefaRepository.getById(id);
		if (Objects.nonNull(tarefa)) {
			tarefaRepository.delete(tarefa);
			tarefaDTO.setMensagem("A tarefa foi removida com sucesso");
			tarefaDTO.setSuccess(Boolean.TRUE);
		} else {
			tarefaDTO.setMensagem("A tarefa não foi removida");
			tarefaDTO.setSuccess(Boolean.FALSE);
		}
		return tarefaDTO;
	}

	public TarefaDTO alterarTarefa(String titulo, Tarefa tarefa) {
		TarefaDTO tarefaDTO = new TarefaDTO();
		Tarefa tarefaModel = tarefaRepository.checkTituloTarefa(titulo);
		if (Objects.nonNull(tarefaModel)) {
			if (tarefa.getTitulo() == null) {
				log.error("ERRO: O campo Titulo é obrigatório");
				tarefaDTO.setSuccess(Boolean.FALSE);
				tarefaDTO.setMensagem("O campo Titulo é obrigatório");
				return tarefaDTO;
			}

			if (!titulo.equals(tarefa.getTitulo())) {
				Tarefa novaTarefaModel = tarefaRepository.checkTituloTarefa(tarefa.getTitulo());
				if (Objects.isNull(novaTarefaModel)) {
					tarefaModel.setTitulo(tarefa.getTitulo());
					tarefaModel.setDescricao(tarefa.getDescricao());
					tarefaModel.setPrazo(tarefa.getPrazo());

					tarefaRepository.save(tarefaModel);

					tarefaDTO.setMensagem("A tarefa " + tarefa.getTitulo() + " foi salva com sucesso.");
					tarefaDTO.setSuccess(Boolean.TRUE);
				} else {
					tarefaDTO.setSuccess(Boolean.FALSE);
					tarefaDTO.setMensagem("Já existe uma tarefa com esse nome.");
					return tarefaDTO;
				}
			} else {
				tarefaModel.setTitulo(tarefa.getTitulo());
				tarefaModel.setDescricao(tarefa.getDescricao());
				tarefaModel.setPrazo(tarefa.getPrazo());

				tarefaRepository.save(tarefaModel);

				tarefaDTO.setMensagem("A tarefa " + tarefa.getTitulo() + " foi salva com sucesso.");
				tarefaDTO.setSuccess(Boolean.TRUE);
			}

			if (tarefa.getDepartamento() != null) {
				tarefaModel.setDepartamento(tarefa.getDepartamento());
			}

			if (tarefaModel.getDepartamento() != null) {
				tarefaDTO.setDepartamento(tarefaModel.getDepartamento().getTitulo());
				tarefaDTO.setDepartamentoId(tarefaModel.getDepartamento().getId());
			}

			tarefaDTO.setId(tarefa.getId());
			tarefaDTO.setTitulo(tarefa.getTitulo());
			tarefaDTO.setDescricao(tarefa.getDescricao());
			tarefaDTO.setPrazo(tarefa.getPrazo());
			tarefaDTO.setOrdem_apresentacao(tarefa.getOrdem_apresentacao());

			return tarefaDTO;

		} else {
			tarefaDTO.setMensagem("A tarefa não foi alterada.");
			tarefaDTO.setSuccess(Boolean.FALSE);
			return tarefaDTO;
		}
	}

	@Transactional(readOnly = true)
	public List<TarefaDTO> listarTarefasPendentes() {
		List<TarefaDTO> tarefasPendentes = new ArrayList<>();
		Pageable pageable = PageRequest.of(0, 3);
		List<Tarefa> tarefas = tarefaRepository.findTarefasSemAlocacao(pageable);

		for (Tarefa tarefa : tarefas) {
			TarefaDTO tarefaDTO = new TarefaDTO();
			tarefaDTO.setId(tarefa.getId());
			tarefaDTO.setDescricao(tarefa.getDescricao());
			// VERIFICA SE DEPARTAMENTO NÃO É NULL
			if (tarefa.getDepartamento() != null) {
				tarefaDTO.setDepartamento(tarefa.getDepartamento().getTitulo());
			} else {
				tarefaDTO.setDepartamento("Sem departamento");
			}
			tarefaDTO.setDuracao(tarefa.getDuracao());
			tarefaDTO.setPrazo(tarefa.getPrazo());
			tarefaDTO.setTitulo(tarefa.getTitulo());
			tarefasPendentes.add(tarefaDTO);
		}

		return tarefasPendentes;
	}

	public TarefaDTO salvarTarefaOrder(List<Tarefa> tarefaList) throws ParseException {
		TarefaDTO tarefaDTO = new TarefaDTO();
		try {
			for (Tarefa itemTarefa : tarefaList) {
				Tarefa tarefa = tarefaRepository.checkTituloTarefa(itemTarefa.getTitulo());
				if (!Objects.equals(itemTarefa.getOrdem_apresentacao(), tarefa.getOrdem_apresentacao())) {
					tarefa.setOrdem_apresentacao(itemTarefa.getOrdem_apresentacao());
					tarefaRepository.save(tarefa);
				}
			}
			tarefaDTO.setSuccess(Boolean.TRUE);
			tarefaDTO.setMensagem("A ordem das tarefas foi salva com sucesso.");
			return tarefaDTO;
		} catch (Exception e) {
			tarefaDTO.setSuccess(Boolean.FALSE);
			tarefaDTO.setMensagem("Houve um erro ao salvar a ordem das tarefas.");
			return tarefaDTO;
		}
	}

	// Feature 1 - Em Andamento
	@Transactional(readOnly = true)
	public List<TarefaDTO> listarTarefasEmAndamento() {
		List<Tarefa> tarefas = tarefaRepository.findTarefasEmAndamento();
		return tarefas.stream().map(Tarefa::toDTO).collect(Collectors.toList());
	}

	@Transactional(readOnly = true)
	public long contarTarefasEmAndamento() {
		return tarefaRepository.countTarefasEmAndamento();
	}

	@Transactional(readOnly = true)
	public long contarVencidas() {
		return tarefaRepository.countVencidas(LocalDate.now());
	}

	@Transactional(readOnly = true) // Feature 2 - Admin counts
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

	// Feature 3 - User panel

	@Transactional(readOnly = true)
	public List<TarefaDTO> getTarefasByPessoa(Long pessoaId) {
		List<Tarefa> tarefas = tarefaRepository.findByPessoaId(pessoaId);
		return tarefas.stream().map(this::montarDTOComPessoasAlocadas).collect(Collectors.toList());
	}

	public TarefaDTO iniciarTarefa(Long tarefaId, String email) {
		Tarefa tarefa = tarefaRepository.findById(tarefaId)
				.orElseThrow(() -> new EntityNotFoundException("Tarefa não encontrada."));
		Pessoa pessoa = pessoaRepository.findByEmail(email)
				.orElseThrow(() -> new EntityNotFoundException("Pessoa não encontrada."));

		if (tarefa.getPessoa() == null || !tarefa.getPessoa().getId().equals(pessoa.getId())) {
			throw new AccessDeniedException("Você não foi alocado nesta tarefa.");
		}

		tarefa.setEmAndamento(true);
		tarefaRepository.save(tarefa);
		return tarefa.toDTO();
	}

	/*
	 * public Object enviarMensagem(Long tarefaId, String remetenteEmail, String
	 * texto) {
	 * Tarefa tarefa = tarefaRepository.findById(tarefaId)
	 * .orElseThrow(() -> new EntityNotFoundException("Tarefa não encontrada."));
	 * 
	 * Mensagem mensagem = new Mensagem();
	 * mensagem.setTarefa(tarefa);
	 * mensagem.setRemetenteEmail(remetenteEmail);
	 * mensagem.setTexto(texto);
	 * mensagem.setDataCriacao(LocalDateTime.now());
	 * mensagem.setRespondida(false);
	 * 
	 * mensagemRepository.save(mensagem);
	 * 
	 * // ← NOVO: notifica o admin sobre a nova mensagem
	 * notificacaoService.criarNotificacaoParaAdmin(
	 * tarefaId,
	 * "Nova mensagem de " + remetenteEmail + " na tarefa \"" + tarefa.getTitulo() +
	 * "\"");
	 * 
	 * return java.util.Map.of(
	 * "id", mensagem.getId(),
	 * "tarefaId", tarefaId,
	 * "remetenteEmail", remetenteEmail,
	 * "texto", texto,
	 * "dataCriacao", mensagem.getDataCriacao().toString(),
	 * "respondida", false);
	 * }
	 */

	public Object enviarMensagem(Long tarefaId, String remetenteEmail, String texto) {
		return enviarMensagemParaAdmin(tarefaId, remetenteEmail, texto);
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

		notificacaoService.criarNotificacaoParaAdmin(
				tarefaId,
				"Nova mensagem de " + remetenteEmail + " na tarefa \"" + tarefa.getTitulo() + "\"");

		return java.util.Map.of(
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
			String departamento = tarefa.getDepartamento() != null
					? tarefa.getDepartamento().getTitulo()
					: "Sem departamento";

			String status = tarefa.isFinalizado() ? "Finalizada"
					: tarefa.isEmAndamento() ? "Em Andamento"
							: "Pendente";

			String prazoStr = tarefa.getPrazo() != null
					? tarefa.getPrazo().toString()
					: "Nao definido";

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

			log.info("[IA] Resposta automatica gerada para tarefa id={}", tarefaId);
		} catch (Exception e) {
			log.error("[IA] Erro ao gerar resposta automatica: {}", e.getMessage());
			mensagem.setResposta(
					"Nao consegui gerar uma resposta da IA neste momento. Tente novamente ou envie a mensagem ao administrador.");
			mensagem.setAdminEmail("ia-assistente@sistema.com");
			mensagem.setDataResposta(LocalDateTime.now(ZoneOffset.UTC));
			mensagem.setRespondida(true);
			mensagemRepository.save(mensagem);
		}

		return java.util.Map.of(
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

	/**
	 * Monta um texto simples com as últimas mensagens já respondidas desta
	 * tarefa (excluindo a mensagem recém-criada), para dar memória de
	 * conversa ao assistente de IA (Feature 1). Limita às 5 trocas mais
	 * recentes para não estourar o contexto do prompt.
	 */
	private String montarHistoricoConversa(Tarefa tarefa, Long idMensagemAtual) {
		if (tarefa.getMensagens() == null || tarefa.getMensagens().isEmpty()) {
			return "";
		}

		return tarefa.getMensagens().stream()
				.filter(m -> m.isRespondida() && !Objects.equals(m.getId(), idMensagemAtual))
				.sorted((a, b) -> a.getDataCriacao().compareTo(b.getDataCriacao()))
				.skip(Math.max(0, tarefa.getMensagens().size() - 5))
				.map(m -> "Colaborador: " + m.getTexto() + "\nAssistente: " + m.getResposta())
				.collect(Collectors.joining("\n\n"));
	}

	/**
	 * Monta a lista de nomes das pessoas atualmente alocadas na tarefa, para
	 * que o assistente de IA (Feature 1) possa referenciar a equipe quando
	 * relevante.
	 */
	private String montarEquipeAlocada(Tarefa tarefa) {
		if (tarefa.getAlocacoes() == null || tarefa.getAlocacoes().isEmpty()) {
			return "";
		}

		return tarefa.getAlocacoes().stream()
				.filter(a -> a.getPessoa() != null)
				.map(a -> a.getPessoa().getNome())
				.filter(Objects::nonNull)
				.collect(Collectors.joining(", "));
	}

	public Object responderMensagem(Long mensagemId, String adminEmail, String resposta) {
		Mensagem mensagem = mensagemRepository.findById(mensagemId)
				.orElseThrow(() -> new EntityNotFoundException("Mensagem n\u00e3o encontrada."));

		if (mensagem.isRespondida()) {
			throw new IllegalStateException("Esta mensagem j\u00e1 foi respondida.");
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
		tarefa.setNotificacaoVencimentoEnviada(false); // permite reenvio se vencer de novo
		tarefaRepository.save(tarefa);

		// Notifica todas as pessoas alocadas
		if (tarefa.getAlocacoes() != null) {
			for (TarefaAlocacao al : tarefa.getAlocacoes()) {
				if (al.getPessoa() != null && al.getPessoa().getEmail() != null) {
					notificacaoService.criarNotificacao(
							al.getPessoa().getEmail(),
							tarefaId,
							"✅ Prazo prorrogado! A tarefa \"" + tarefa.getTitulo()
									+ "\" tem novo prazo: " + novoPrazo);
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
		tarefa.setPessoa(null); // remove referência direta
		tarefaRepository.save(tarefa);

		// Notifica e depois remove todas as alocações
		List<TarefaAlocacao> alocacoes = tarefaAlocacaoRepository.findByTarefaId(tarefaId);
		for (TarefaAlocacao al : alocacoes) {
			if (al.getPessoa() != null && al.getPessoa().getEmail() != null) {
				notificacaoService.criarNotificacao(
						al.getPessoa().getEmail(),
						tarefaId,
						"🔴 A tarefa \"" + tarefa.getTitulo()
								+ "\" foi encerrada pelo administrador. Você foi desalocado(a).");
			}
		}

		// Remove todas as alocações da tarefa
		tarefaAlocacaoRepository.deleteAll(alocacoes);

		return Map.of("success", true, "mensagem", "Tarefa encerrada com sucesso.");
	}

	@Transactional
	public Object editarTarefaAdmin(Long tarefaId, String titulo, String descricao, java.time.LocalDate prazo) {
		Tarefa tarefa = tarefaRepository.findById(tarefaId)
				.orElseThrow(() -> new EntityNotFoundException("Tarefa não encontrada."));

		// Verifica se outro título já existe (somente se o título mudou)
		if (!tarefa.getTitulo().equalsIgnoreCase(titulo) && tarefaRepository.existsByTituloIgnoreCase(titulo)) {
			return Map.of("success", false, "mensagem", "Já existe uma tarefa com esse título.");
		}

		tarefa.setTitulo(titulo);
		if (descricao != null)
			tarefa.setDescricao(descricao);
		if (prazo != null) {
			tarefa.setPrazo(prazo);
			tarefa.setNotificacaoVencimentoEnviada(false); // permite reenvio se vencer de novo
		}
		tarefaRepository.save(tarefa);

		return Map.of("success", true, "mensagem", "Tarefa atualizada com sucesso.",
				"id", tarefa.getId(), "titulo", tarefa.getTitulo());
	}

	@Transactional(readOnly = true)
	public List<TarefaDTO> listarVencidas() {
		return tarefaRepository.findVencidas(LocalDate.now())
				.stream()
				.map(this::montarDTOComPessoasAlocadas)
				.collect(Collectors.toList());
	}

	private TarefaDTO montarDTOComPessoasAlocadas(Tarefa tarefa) {
		TarefaDTO dto = tarefa.toDTO();
		List<Map<String, Object>> pessoasAlocadas = tarefaAlocacaoRepository.findByTarefaId(tarefa.getId()).stream()
				.filter(alocacao -> alocacao.getPessoa() != null)
				.map(alocacao -> {
					Map<String, Object> pessoaMap = new java.util.LinkedHashMap<>();
					pessoaMap.put("id", alocacao.getPessoa().getId());
					pessoaMap.put("nome", alocacao.getPessoa().getNome());
					pessoaMap.put("email", alocacao.getPessoa().getEmail());
					return pessoaMap;
				})
				.collect(Collectors.toList());
		dto.setPessoasAlocadas(pessoasAlocadas);
		return dto;
	}

}
