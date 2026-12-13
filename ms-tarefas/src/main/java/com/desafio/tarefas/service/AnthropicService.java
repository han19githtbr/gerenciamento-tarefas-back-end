package com.desafio.tarefas.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
public class AnthropicService {

    private static final String ANTHROPIC_URL = "https://api.anthropic.com/v1/messages";
    private static final String API_VERSION = "2023-06-01";
    private static final int TIMEOUT_SECS = 20;
    private static final double TEMPERATURE_DETERMINISTICA = 0.2;
    private static final double TEMPERATURE_NATURAL = 0.65;
    private static final int MAX_TOKENS_CURTO = 200;
    private static final int MAX_TOKENS_MEDIO = 400;
    private static final int MAX_TOKENS_PRAZO = 500;
    private static final int MAX_TOKENS_DESCRICAO = 450;
    private static final int DESCRICAO_MAX_CHARS = 900;
    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    @Value("${anthropic.api.key:}")
    private String apiKey;

    @Value("${anthropic.model:claude-sonnet-5-5}")
    private String model;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(TIMEOUT_SECS))
            .build();

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final Retry retry = Retry.of("anthropic-api", RetryConfig.<HttpResponse<String>>custom()
            .maxAttempts(3)
            .waitDuration(Duration.ofMillis(500))
            .retryOnResult(res -> res.statusCode() == 429 || res.statusCode() >= 500)
            .retryExceptions(IOException.class)
            .build());

    @Autowired(required = false)
    private ObjectProvider<MeterRegistry> meterRegistryProvider;

    /**
     * Estimativa de prazo. {@code dias} sao DIAS UTEIS (a data final pula sabados e domingos).
     * {@code horas} = esforco total estimado; {@code confianca} = Alta | Media | Baixa
     * (Baixa quando a descricao e vaga ou ausente).
     */
    @Getter
    public static class PrazoSugerido {
        private final int dias;
        private final String complexidade;
        private final String justificativa;
        private final int horas;
        private final String confianca;

        public PrazoSugerido(int dias, String complexidade, String justificativa) {
            this(dias, complexidade, justificativa, 0, "Média");
        }

        public PrazoSugerido(int dias, String complexidade, String justificativa, int horas, String confianca) {
            this.dias = dias;
            this.complexidade = complexidade;
            this.justificativa = justificativa;
            this.horas = horas;
            this.confianca = confianca;
        }

        public static PrazoSugerido fallback() {
            return new PrazoSugerido(7, "Média",
                    "Não foi possível estimar automaticamente; usando prazo padrão de 7 dias úteis.", 0, "Baixa");
        }
    }

    /** Soma {@code dias} dias uteis (seg-sex) a partir de {@code inicio}, sem contar o proprio dia. */
    public static LocalDate adicionarDiasUteis(LocalDate inicio, int dias) {
        LocalDate data = inicio;
        int restantes = Math.max(dias, 0);
        while (restantes > 0) {
            data = data.plusDays(1);
            DayOfWeek d = data.getDayOfWeek();
            if (d != DayOfWeek.SATURDAY && d != DayOfWeek.SUNDAY) {
                restantes--;
            }
        }
        // se o inicio cair no fim de semana e dias == 0, empurra para a segunda-feira
        while (data.getDayOfWeek() == DayOfWeek.SATURDAY || data.getDayOfWeek() == DayOfWeek.SUNDAY) {
            data = data.plusDays(1);
        }
        return data;
    }

    public static LocalDate hoje() {
        return LocalDate.now(FUSO);
    }

    public String gerarRespostaParaMensagem(
            String tarefaTitulo,
            String tarefaDescricao,
            String prazo,
            String departamento,
            String status,
            String perguntaUsuario,
            String historicoConversa,
            String equipeAlocada) {

        String system = "Você é um assistente de gerenciamento de tarefas, atuando como um coordenador " +
                "experiente e objetivo. Responda sempre em português, de forma direta e prática, em no " +
                "máximo 3 parágrafos. Não use markdown, listas ou formatação especial — apenas texto simples. " +
                "Use o histórico da conversa (quando houver) para não repetir informações já dadas e para " +
                "manter continuidade entre as perguntas do colaborador. Quando fizer sentido, você pode " +
                "mencionar os colegas alocados na tarefa (por nome) como referência de com quem o colaborador " +
                "pode alinhar o trabalho. Se a pergunta fugir do escopo da tarefa ou exigir uma decisão que só " +
                "o administrador pode tomar, diga isso claramente e sugira o encaminhamento pelo canal " +
                "\"Enviar ao admin\".";

        StringBuilder contexto = new StringBuilder();
        contexto.append("Contexto da tarefa:\n")
                .append("- Título: ").append(tarefaTitulo).append('\n')
                .append("- Descrição: ").append(tarefaDescricao).append('\n')
                .append("- Prazo: ").append(prazo).append('\n')
                .append("- Departamento: ").append(departamento).append('\n')
                .append("- Status: ").append(status).append('\n');

        if (equipeAlocada != null && !equipeAlocada.isBlank()) {
            contexto.append("- Equipe alocada: ").append(equipeAlocada).append('\n');
        }

        if (historicoConversa != null && !historicoConversa.isBlank()) {
            contexto.append("\nHistórico de mensagens anteriores nesta tarefa:\n")
                    .append(historicoConversa).append('\n');
        }

        contexto.append("\nNova mensagem do colaborador: \"").append(perguntaUsuario).append("\"");

        return chamarAPI(system, contexto.toString(), TEMPERATURE_NATURAL, MAX_TOKENS_MEDIO,
                "Obrigado pela sua mensagem. O administrador irá analisá-la em breve.");
    }

    public PrazoSugerido sugerirPrazoDetalhado(String titulo, String descricao, String departamento) {
        String system = "Você é um gerente de projetos sênior especialista em estimativas. Estime o prazo " +
                "REALISTA para concluir UMA tarefa, contando apenas DIAS ÚTEIS (segunda a sexta) de uma pessoa " +
                "dedicada, incluindo o tempo de revisão/validação.\n\n" +
                "Método (raciocine internamente, não escreva o raciocínio):\n" +
                "1. Identifique o que precisa ser entregue e o tipo de trabalho típico do departamento.\n" +
                "2. Quebre mentalmente em etapas e estime o esforço total em horas.\n" +
                "3. Converta em dias úteis considerando ~5 horas produtivas por dia, e some reuniões, dependências " +
                "e revisão quando a descrição indicar integração, aprovação de terceiros ou múltiplas entregas.\n" +
                "4. Se a descrição for curta, vaga ou ausente, assuma o escopo mais provável e reduza a confiança.\n\n" +
                "Referência de complexidade: Simples = até 4 horas (1 dia útil); Média = 1 a 3 dias úteis; " +
                "Complexa = 4 a 10 dias úteis; Muito complexa = mais de 10 dias úteis. " +
                "Nunca devolva menos de 1 nem mais de 90 dias úteis.\n\n" +
                "Responda APENAS com um objeto JSON válido, sem markdown e sem texto antes ou depois:\n" +
                "{\"horas\": <inteiro>, \"diasUteis\": <inteiro>, " +
                "\"complexidade\": \"Simples|Média|Complexa|Muito complexa\", " +
                "\"confianca\": \"Alta|Média|Baixa\", " +
                "\"justificativa\": \"<1 frase curta em português citando o principal fator da estimativa>\"}";

        LocalDate hoje = hoje();
        String descricaoInformada = descricao == null || descricao.isBlank()
                ? "(não informada — estimativa menos confiável)" : descricao;
        String user = String.format(
                "Hoje é %s, %s.\nTítulo: %s\nDescrição: %s\nDepartamento: %s",
                hoje.getDayOfWeek().getDisplayName(TextStyle.FULL, new Locale("pt", "BR")), hoje,
                titulo, descricaoInformada,
                departamento == null || departamento.isBlank() ? "Não informado" : departamento);

        String raw = chamarAPI(system, user, TEMPERATURE_DETERMINISTICA, MAX_TOKENS_PRAZO, null);

        if (raw == null || raw.isBlank()) {
            return PrazoSugerido.fallback();
        }

        PrazoSugerido resultado = tentarParsearJsonDePrazo(raw);
        return resultado != null ? resultado : PrazoSugerido.fallback();
    }

    private PrazoSugerido tentarParsearJsonDePrazo(String raw) {
        String jsonCandidato = extrairPrimeiroObjetoJson(raw);
        if (jsonCandidato == null) {
            return null;
        }

        try {
            JsonNode node = objectMapper.readTree(jsonCandidato);
            // aceita "diasUteis" (novo) ou "dias" (formato antigo)
            int dias = node.path("diasUteis").asInt(node.path("dias").asInt(0));
            int horas = Math.max(0, node.path("horas").asInt(0));
            if (dias <= 0 && horas > 0) {
                dias = (int) Math.ceil(horas / 5.0);
            }
            if (dias <= 0) {
                return null;
            }
            dias = Math.min(90, Math.max(1, dias));
            String complexidade = node.path("complexidade").asText("Média");
            String confianca = node.path("confianca").asText("Média");
            String justificativa = node.path("justificativa").asText("Estimativa gerada pela IA.");
            return new PrazoSugerido(dias, complexidade, justificativa, horas, confianca);
        } catch (Exception e) {
            log.error("[AnthropicService] Falha ao parsear JSON de prazo: {}", e.getMessage());
            return null;
        }
    }

    private String extrairPrimeiroObjetoJson(String texto) {
        Matcher matcher = Pattern.compile("\\{.*\\}", Pattern.DOTALL).matcher(texto);
        return matcher.find() ? matcher.group() : null;
    }

    public String gerarDescricao(String titulo, String departamento) {
        return gerarDescricao(titulo, departamento, null);
    }

    /**
     * Gera (ou, se {@code descricaoAtual} vier preenchida, aprimora) a descricao da tarefa.
     * Formato: 3 linhas — Objetivo / Escopo / Entrega — com no maximo {@value #DESCRICAO_MAX_CHARS} caracteres.
     */
    public String gerarDescricao(String titulo, String departamento, String descricaoAtual) {
        String system = "Você é um analista de projetos sênior. Escreva a descrição de uma tarefa a partir do " +
                "título e do departamento, em português do Brasil, em TEXTO SIMPLES (sem markdown, sem emojis, " +
                "sem asteriscos, sem marcadores) com exatamente 3 linhas neste formato:\n" +
                "Objetivo: <1 frase começando com verbo no infinitivo, explicando o resultado esperado e por quê>\n" +
                "Escopo: <2 a 4 atividades concretas separadas por ponto e vírgula, típicas do departamento>\n" +
                "Entrega: <1 frase com o critério verificável de que a tarefa está concluída>\n\n" +
                "Regras: NUNCA repita o título literalmente; elabore a partir dele. Use vocabulário do domínio do " +
                "departamento. Não invente nomes, números, datas, ferramentas específicas ou pessoas que não " +
                "estejam no texto de entrada. Se o título for vago, assuma a interpretação mais comum e mantenha " +
                "o texto genérico o bastante para ser correto. Máximo de 600 caracteres no total. Responda só com " +
                "as 3 linhas.";

        StringBuilder user = new StringBuilder();
        user.append("Título da tarefa: ").append(titulo).append('\n')
            .append("Departamento: ")
            .append(departamento == null || departamento.isBlank() ? "Não informado" : departamento);
        if (descricaoAtual != null && !descricaoAtual.isBlank()) {
            user.append("\nDescrição atual escrita pelo usuário (preserve todos os fatos dela e aprimore a " +
                    "clareza e a completude): ").append(descricaoAtual.trim());
        }

        String resultado = chamarAPI(system, user.toString(), TEMPERATURE_NATURAL, MAX_TOKENS_DESCRICAO, null);

        if (resultado == null || resultado.isBlank()) {
            return null;
        }

        resultado = limparDescricao(resultado);

        String tituloNormalizado = normalizar(titulo);
        String resultadoNormalizado = normalizar(resultado);
        if (resultadoNormalizado.equals(tituloNormalizado)
                || resultadoNormalizado.length() <= tituloNormalizado.length() + 5) {
            log.warn("[AnthropicService] Descrição gerada é praticamente igual ao título. Descartando.");
            return null;
        }

        return resultado;
    }

    /** Remove markdown residual e limita o tamanho (a coluna aceita 1000 caracteres). */
    static String limparDescricao(String texto) {
        String limpo = texto.replace("\r", "")
                .replaceAll("[*`#]+", "")
                .replaceAll("(?m)^\\s*[-•]\\s+", "")
                .replaceAll("[ \\t]+", " ")
                .replaceAll("\\n{3,}", "\n\n")
                .trim();
        if (limpo.length() > DESCRICAO_MAX_CHARS) {
            limpo = limpo.substring(0, DESCRICAO_MAX_CHARS - 1).trim() + "…";
        }
        return limpo;
    }

    private String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.trim().toLowerCase().replaceAll("[.!?]+$", "");
    }

    /**
     * Gera o texto curto do alerta "vence amanha" (notificacao in-app, push e e-mail).
     * Nunca lanca excecao: sem chave de API ou em caso de falha devolve o texto padrao.
     */
    public String gerarMensagemLembrete(
            String tarefaTitulo,
            String tarefaDescricao,
            String prazo,
            String departamento,
            String status) {

        String fallback = "⏰ Lembrete: a tarefa \"" + tarefaTitulo + "\" vence amanhã! Prazo: " + prazo;

        String system = "Você escreve alertas curtos de prazo para um app de gerenciamento de tarefas. " +
                "Escreva em português do Brasil, em UMA ou DUAS frases, com no máximo 180 caracteres no total. " +
                "Deixe claro que a tarefa vence amanhã e cite o título. Se a descrição ou o status ajudarem, " +
                "dê uma dica prática e específica do que priorizar hoje. Tom amigável e objetivo, sem culpar " +
                "ninguém. Comece com o emoji ⏰. Sem markdown, sem aspas ao redor, sem saudação.";

        StringBuilder contexto = new StringBuilder();
        contexto.append("- Título: ").append(tarefaTitulo).append('\n')
                .append("- Prazo (amanhã): ").append(prazo).append('\n');
        if (departamento != null && !departamento.isBlank()) {
            contexto.append("- Departamento: ").append(departamento).append('\n');
        }
        if (status != null && !status.isBlank()) {
            contexto.append("- Status: ").append(status).append('\n');
        }
        if (tarefaDescricao != null && !tarefaDescricao.isBlank()) {
            String desc = tarefaDescricao.length() > 500 ? tarefaDescricao.substring(0, 500) : tarefaDescricao;
            contexto.append("- Descrição: ").append(desc).append('\n');
        }

        String texto = chamarAPI(system, contexto.toString(), TEMPERATURE_NATURAL, MAX_TOKENS_CURTO, fallback);
        return normalizarAlerta(texto, fallback);
    }

    /** Remove quebras de linha/aspas e limita o tamanho para caber em notificacao (coluna de 255 chars). */
    private static String normalizarAlerta(String texto, String fallback) {
        if (texto == null) {
            return fallback;
        }
        String limpo = texto.replaceAll("\\s+", " ").trim();
        if (limpo.length() >= 2 && limpo.startsWith("\"") && limpo.endsWith("\"")) {
            limpo = limpo.substring(1, limpo.length() - 1).trim();
        }
        if (limpo.isEmpty()) {
            return fallback;
        }
        return limpo.length() > 220 ? limpo.substring(0, 217) + "..." : limpo;
    }

    private String chamarAPI(String system, String userContent, double temperature, int maxTokens, String fallback) {
        incrementMetric("ia.requests.total");

        if (apiKey == null || apiKey.isBlank()) {
            log.warn("[AnthropicService] ANTHROPIC_API_KEY não configurada. Retornando fallback.");
            incrementMetric("ia.requests.fallback");
            return fallback;
        }

        try {
            ObjectNode root = objectMapper.createObjectNode();
            root.put("model", model);
            root.put("max_tokens", maxTokens);
            root.put("temperature", temperature);
            if (system != null && !system.isBlank()) {
                root.put("system", system);
            }

            ArrayNode messages = root.putArray("messages");
            ObjectNode userMessage = messages.addObject();
            userMessage.put("role", "user");
            userMessage.put("content", userContent);

            String body = objectMapper.writeValueAsString(root);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(ANTHROPIC_URL))
                    .timeout(Duration.ofSeconds(TIMEOUT_SECS))
                    .header("Content-Type", "application/json")
                    .header("x-api-key", apiKey)
                    .header("anthropic-version", API_VERSION)
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            Supplier<HttpResponse<String>> callSupplier = Retry.decorateSupplier(retry, () -> {
                try {
                    return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException(e);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });

            HttpResponse<String> response = callSupplier.get();

            if (response.statusCode() != 200) {
                log.error("[AnthropicService] Erro HTTP {}: {}", response.statusCode(), response.body());
                incrementMetric("ia.requests.fallback");
                return fallback;
            }

            JsonNode responseRoot = objectMapper.readTree(response.body());
            JsonNode content = responseRoot.path("content");
            if (content.isArray() && content.size() > 0) {
                String texto = content.get(0).path("text").asText(fallback);
                return texto == null ? fallback : texto.trim();
            }

            incrementMetric("ia.requests.fallback");
            return fallback;
        } catch (Exception e) {
            log.error("[AnthropicService] Falha na chamada à API: {}", e.getMessage());
            incrementMetric("ia.requests.fallback");
            return fallback;
        }
    }

    private void incrementMetric(String name) {
        if (meterRegistryProvider == null) {
            return;
        }
        MeterRegistry registry = meterRegistryProvider.getIfAvailable();
        if (registry != null) {
            registry.counter(name).increment();
        }
    }
}
