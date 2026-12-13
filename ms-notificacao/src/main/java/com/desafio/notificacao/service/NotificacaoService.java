package com.desafio.notificacao.service;

import com.desafio.notificacao.client.TarefaClient;
import com.desafio.notificacao.client.TarefaClient.TarefaResumo;
import com.desafio.notificacao.model.Notificacao;
import com.desafio.notificacao.repository.NotificacaoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityNotFoundException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificacaoService {

    private final NotificacaoRepository notificacaoRepository;
    private final TarefaClient tarefaClient;
    private final EmailService emailService;

    @Value("${admin.email:}")
    private String adminEmail;

    public void criarNotificacao(String email, Long tarefaId, String msg) {
        if (email == null || email.isBlank()) {
            return;
        }
        Notificacao n = new Notificacao();
        n.setDestinatarioEmail(email);
        n.setTarefaId(tarefaId);
        n.setMensagem(msg);
        n.setLida(false);
        n.setDataCriacao(LocalDateTime.now());
        notificacaoRepository.save(n);
    }

    public void criarNotificacaoPrazoVencido(String email, Long tarefaId, String tituloTarefa) {
        if (email == null || email.isBlank()) {
            return;
        }
        Notificacao n = new Notificacao();
        n.setDestinatarioEmail(email);
        n.setTarefaId(tarefaId);
        n.setMensagem("📋 PRAZO VENCIDO — Tarefa: \"" + tituloTarefa
                + "\". Responda ao administrador: A) Preciso de um prazo maior  B) Não estou conseguindo executar a tarefa");
        n.setTipo("PRAZO_VENCIDO");
        n.setLida(false);
        n.setDataCriacao(LocalDateTime.now());
        notificacaoRepository.save(n);
    }

    public static final String TIPO_LEMBRETE_PRAZO = "LEMBRETE_PRAZO";

    /**
     * Cria o lembrete D-1 (tipo {@code LEMBRETE_PRAZO}) uma unica vez por usuario/tarefa.
     * O scheduler republica o evento a cada 2h; se ja existe um lembrete recente, nada e criado.
     *
     * @return {@code true} se criou um novo lembrete, {@code false} se ja existia (duplicado)
     */
    public boolean criarLembretePrazo(String email, Long tarefaId, String msg) {
        if (email == null || email.isBlank()) {
            return false;
        }
        LocalDateTime janela = LocalDateTime.now().minusHours(20);
        if (notificacaoRepository.existsByDestinatarioEmailAndTarefaIdAndTipoAndDataCriacaoAfter(
                email, tarefaId, TIPO_LEMBRETE_PRAZO, janela)) {
            return false;
        }
        criarNotificacaoTipada(email, tarefaId, msg, TIPO_LEMBRETE_PRAZO);
        return true;
    }

    /** Quantidade de lembretes D-1 nao lidos (numero exibido no icone do app). */
    @Transactional(readOnly = true)
    public long contarLembretesPendentes(String email) {
        return notificacaoRepository.countByDestinatarioEmailAndLidaFalseAndTipo(email, TIPO_LEMBRETE_PRAZO);
    }

    public void criarNotificacaoParaAdmin(Long tarefaId, String msg) {
        criarNotificacao(adminEmail, tarefaId, msg);
    }

    public void criarNotificacaoTipada(String email, Long tarefaId, String msg, String tipo) {
        if (email == null || email.isBlank()) {
            return;
        }
        Notificacao n = new Notificacao();
        n.setDestinatarioEmail(email);
        n.setTarefaId(tarefaId);
        n.setMensagem(msg);
        n.setTipo(tipo);
        n.setLida(false);
        n.setDataCriacao(LocalDateTime.now());
        notificacaoRepository.save(n);
    }

    @Transactional(readOnly = true)
    public List<Notificacao> getNotificacoesPendentes(String email) {
        return notificacaoRepository.findByDestinatarioEmailAndLidaFalse(email);
    }

    @Transactional(readOnly = true)
    public List<Notificacao> getNotificacoesConclusaoPendentes(String email) {
        return notificacaoRepository.findByDestinatarioEmailAndLidaFalse(email).stream()
                .filter(n -> "CONCLUSAO_PENDENTE".equals(n.getTipo()))
                .collect(Collectors.toList());
    }

    @Transactional
    public void marcarComoLida(Long id) {
        notificacaoRepository.findById(id).ifPresent(n -> {
            n.setLida(true);
            notificacaoRepository.save(n);
        });
    }

    @Transactional
    public void aprovarConclusao(Long notifId, Long tarefaId) {
        notificacaoRepository.findById(notifId).ifPresent(n -> {
            n.setLida(true);
            notificacaoRepository.save(n);
        });
        TarefaResumo resultado = tarefaClient.finalizar(tarefaId);
        if (resultado == null) {
            log.warn("Nao foi possivel finalizar tarefa {} em ms-tarefas durante aprovacao da notificacao {}",
                    tarefaId, notifId);
        }
    }

    @Transactional
    public Map<String, Object> responderVencimento(Long notifId, String email, String opcao) {
        Notificacao notif = notificacaoRepository.findById(notifId).orElse(null);
        if (notif == null || !notif.getDestinatarioEmail().equals(email)) {
            throw new IllegalStateException("Notificação não encontrada.");
        }

        notif.setLida(true);
        notificacaoRepository.save(notif);

        Long tarefaId = notif.getTarefaId();
        TarefaResumo tarefa = tarefaId != null ? tarefaClient.findById(tarefaId) : null;
        String titulo = tarefa != null && tarefa.getTitulo() != null ? tarefa.getTitulo() : "ID " + tarefaId;

        String msgAdmin = "A".equals(opcao)
                ? "📩 Usuário " + email + " respondeu na tarefa \"" + titulo + "\": A) Preciso de um prazo maior."
                : "📩 Usuário " + email + " respondeu na tarefa \"" + titulo
                + "\": B) Não estou conseguindo executar a tarefa.";

        criarNotificacaoParaAdmin(tarefaId, msgAdmin);
        emailService.enviarEmail(adminEmail, "Resposta sobre prazo vencido: " + titulo, msgAdmin);

        return Map.of("success", true, "mensagem", "Resposta enviada ao administrador.");
    }

    @Transactional
    public Map<String, Object> notificarConclusao(Long tarefaId, String email) {
        TarefaResumo tarefa = tarefaClient.findById(tarefaId);
        if (tarefa == null) {
            throw new EntityNotFoundException("Tarefa não encontrada.");
        }
        if (tarefa.isFinalizado()) {
            throw new IllegalArgumentException("Tarefa já está concluída.");
        }

        boolean jaExiste = notificacaoRepository.findByDestinatarioEmailAndLidaFalse(adminEmail).stream()
                .anyMatch(n -> "CONCLUSAO_PENDENTE".equals(n.getTipo()) && tarefaId.equals(n.getTarefaId()));
        if (jaExiste) {
            throw new IllegalArgumentException("Já existe uma solicitação de conclusão pendente para esta tarefa.");
        }

        String msg = "✅ Usuário " + email + " concluiu a tarefa \"" + tarefa.getTitulo()
                + "\" antes do prazo e solicita aprovação.";
        criarNotificacaoTipada(adminEmail, tarefaId, msg, "CONCLUSAO_PENDENTE");
        emailService.enviarEmail(adminEmail, "Solicitação de conclusão: " + tarefa.getTitulo(), msg);

        return Map.of("success", true, "mensagem", "Notificação enviada ao administrador.");
    }
}
