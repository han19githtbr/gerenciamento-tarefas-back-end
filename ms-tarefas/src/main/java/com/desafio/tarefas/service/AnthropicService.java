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
import java.time.Duration;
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

    @Value("${anthropic.api.key:}")
    private String apiKey;

    @Value("${anthropic.model:claude-sonnet-5}")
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

    @Getter
    public static class PrazoSugerido {
        private final int dias;
        private final String complexidade;
        private final String justificativa;

        public PrazoSugerido(int dias, String complexidade, String justificativa) {
            this.dias = dias;
            this.complexidade = complexidade;
            this.justificativa = justificativa;
        }

        public static PrazoSugerido fallback() {
            return new PrazoSugerido(7, "Média",
                    "Não foi possível estimar automaticamente; usando prazo padrão de 7 dias.");
        }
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
        String system = "Você é um especialista em gerenciamento de projetos. Sua tarefa é analisar o " +
                "título, a descrição e o departamento de uma tarefa e estimar um prazo realista para " +
                "concluí-la. Primeiro raciocine internamente sobre a complexidade da tarefa, considerando " +
                "o tipo de trabalho típico do departamento informado (por exemplo: tarefas de tecnologia " +
                "podem envolver desenvolvimento, testes e revisão; tarefas administrativas costumam ser " +
                "mais rápidas). Depois, responda APENAS com um objeto JSON válido, sem markdown, sem texto " +
                "antes ou depois, no seguinte formato exato:\n" +
                "{\"dias\": <inteiro entre 1 e 90>, \"complexidade\": \"Simples|Média|Complexa|Muito complexa\", " +
                "\"justificativa\": \"<uma frase curta explicando a estimativa>\"}";

        String user = String.format(
                "Título: %s\nDescrição: %s\nDepartamento: %s",
                titulo, descricao, departamento == null || departamento.isBlank() ? "Não informado" : departamento);

        String raw = chamarAPI(system, user, TEMPERATURE_DETERMINISTICA, MAX_TOKENS_CURTO, null);

        if (raw == null || raw.isBlank()) {
            return PrazoSugerido.fallback();
        }

        PrazoSugerido resultado = tentarParsearJsonDePrazo(raw);
        return resultado != null ? resultado : PrazoSugerido.fallback();
    }

    private PrazoSugerido tentarParsearJsonDePrazo(String raw) {
        String jsonCandidato = extrairPrimeiroObjetoJson(raw);
        if (jsonCandidato == null) {
            String apenasDigitos = raw.replaceAll("[^0-9]", "");
            if (!apenasDigitos.isEmpty()) {
                try {
                    int dias = Math.min(90, Math.max(1, Integer.parseInt(apenasDigitos.substring(0,
                            Math.min(2, apenasDigitos.length())))));
                    return new PrazoSugerido(dias, "Média", "Estimativa aproximada (formato inesperado da IA).");
                } catch (NumberFormatException ignored) {
                    return null;
                }
            }
            return null;
        }

        try {
            JsonNode node = objectMapper.readTree(jsonCandidato);
            int dias = Math.min(365, Math.max(1, node.path("dias").asInt(7)));
            String complexidade = node.path("complexidade").asText("Média");
            String justificativa = node.path("justificativa").asText("Estimativa gerada pela IA.");
            return new PrazoSugerido(dias, complexidade, justificativa);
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
        String system = "Você é um analista de projetos sênior. Sua tarefa é interpretar o título de uma " +
                "tarefa e, com base no departamento informado, escrever uma descrição profissional e " +
                "realista do que essa tarefa provavelmente envolve. NUNCA repita o título literalmente ou " +
                "quase literalmente — elabore a partir dele. A descrição deve ter de 2 a 3 frases e cobrir: " +
                "(1) o que precisa ser feito, (2) o contexto ou domínio técnico/de negócio envolvido, " +
                "considerando o departamento, e (3) o que se espera como entrega ou critério de conclusão. " +
                "Não invente números, nomes ou prazos específicos. Não use markdown. Texto simples apenas.";

        String user = String.format(
                "Título da tarefa: %s\nDepartamento: %s",
                titulo, departamento == null || departamento.isBlank() ? "Não informado" : departamento);

        String resultado = chamarAPI(system, user, TEMPERATURE_NATURAL, MAX_TOKENS_MEDIO, null);

        if (resultado == null || resultado.isBlank()) {
            return null;
        }

        String tituloNormalizado = normalizar(titulo);
        String resultadoNormalizado = normalizar(resultado);
        if (resultadoNormalizado.equals(tituloNormalizado)
                || resultadoNormalizado.length() <= tituloNormalizado.length() + 5) {
            log.warn("[AnthropicService] Descrição gerada é praticamente igual ao título. Descartando.");
            return null;
        }

        return resultado;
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
