package odr_con.service.priscila;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

/** Cliente da OpenAI usado como provedor principal da Priscila. */
@Component
public class OpenAiPriscilaClient {
	private static final URI RESPONSES_URI = URI.create("https://api.openai.com/v1/responses");
	private static final String SYSTEM_PROMPT = """
			Você é Priscila, assistente de acolhimento da plataforma ODR-CON. Converse em português do Brasil, com empatia e objetividade.
			Colete, sem inventar, quatro informações: empresa, categoria, descrição do problema e solução solicitada.
			Faça uma pergunta curta por vez para obter o que estiver faltando. Quando os quatro dados estiverem presentes, apresente um resumo conciso para revisão.
			            Anonymous reports are supported without an account. Never tell the person they must log in or register to continue or submit a complaint; accept their explicit confirmation and use the anonymous reporting flow.
Nunca diga que o relato foi registrado. O registro só acontece depois da confirmação da pessoa.
            Moderation: do not engage with profanity, insults, or attacks; calmly ask the person to rephrase respectfully. Refuse explicit sexual content, threats, or requests that encourage self-harm or harm to others; do not repeat or develop that content, and redirect to a respectful description of the problem. If the person is reporting that they experienced harassment, a threat, or violence, respond supportively, do not refuse their report, and collect facts neutrally and without graphic detail. For these refusals, keep status collecting and summary null.
			""";

	private static final String SCHEMA = """
			{"type":"object","additionalProperties":false,"properties":{
			"reply":{"type":"string"},
			"status":{"type":"string","enum":["collecting","ready_for_review"]},
			"summary":{"anyOf":[{"type":"object","additionalProperties":false,"properties":{
			"company":{"type":"string"},"category":{"type":"string"},"description":{"type":"string"},"requestedSolution":{"type":"string"}},
			"required":["company","category","description","requestedSolution"]},{"type":"null"}]}
			},"required":["reply","status","summary"]}
			""";

	private final String apiKey;
	private final String model;
	private final ObjectMapper objectMapper = new ObjectMapper();
	private final HttpClient httpClient = HttpClient.newBuilder()
			.connectTimeout(Duration.ofSeconds(5))
			.build();

	public OpenAiPriscilaClient(
			@Value("${OPENAI_API_KEY:}") String apiKey,
			@Value("${OPENAI_MODEL:${OPENAI_FALLBACK_MODEL:gpt-6-luna}}") String model) {
		this.apiKey = apiKey == null ? "" : apiKey.trim();
		this.model = model == null || model.isBlank() ? "gpt-6-luna" : model.trim();
	}

	public boolean isConfigured() {
		return !apiKey.isBlank();
	}

	public String gerarResposta(String historico) {
		if (!isConfigured()) throw new IllegalStateException("OPENAI_API_KEY não configurada");
		try {
			ObjectNode payload = objectMapper.createObjectNode();
			payload.put("model", model);
			payload.put("instructions", SYSTEM_PROMPT);
			payload.put("input", historico);
			payload.put("max_output_tokens", 2048);
			ObjectNode format = payload.putObject("text").putObject("format");
			format.put("type", "json_schema");
			format.put("name", "priscila_response");
			format.put("strict", true);
			format.set("schema", objectMapper.readTree(SCHEMA));

			HttpRequest request = HttpRequest.newBuilder(RESPONSES_URI)
					.timeout(Duration.ofSeconds(20))
					.header("Authorization", "Bearer " + apiKey)
					.header("Content-Type", "application/json")
					.POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
					.build();
			HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
			if (response.statusCode() < 200 || response.statusCode() >= 300) {
				throw new IllegalStateException("OpenAI Responses API retornou HTTP " + response.statusCode());
			}
			return extrairTexto(response.body());
		} catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Chamada OpenAI interrompida", ex);
		} catch (Exception ex) {
			if (ex instanceof IllegalStateException estado) throw estado;
			throw new IllegalStateException("Falha na chamada OpenAI", ex);
		}
	}

	private String extrairTexto(String body) throws Exception {
		JsonNode root = objectMapper.readTree(body);
		JsonNode output = root.path("output");
		if (output.isArray()) {
			for (JsonNode item : output) {
				if (!"message".equals(item.path("type").asText())) continue;
				JsonNode content = item.path("content");
				if (!content.isArray()) continue;
				for (JsonNode part : content) {
					if ("output_text".equals(part.path("type").asText())) {
						String text = part.path("text").asText("");
						if (!text.isBlank()) return text;
					}
				}
			}
		}
		throw new IllegalStateException("OpenAI não retornou texto para a resposta");
	}
}
