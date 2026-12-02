package com.mediconnect.ai;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/** Google Gemini through its REST API (app.ai.mode=gemini). */
@Service
@ConditionalOnProperty(name = "app.ai.mode", havingValue = "gemini")
class GeminiAiService implements AiService {

	static final String REPORT_PROMPT = """
		You help patients understand their own medical reports. Summarise this report in plain language in 3 to 4 short sentences: \
		what was tested and whether the values look normal or not. Do not diagnose and do not suggest treatment. \
		End by advising the patient to discuss the results with their doctor. \
		If you cannot read the file or it is not a medical report, reply with exactly: UNREADABLE""";

	static final String CHAT_PROMPT = """
		You are the wellbeing companion in MediConnect, a hospital app in Bangladesh. Listen with warmth, reply in 2 to 4 short sentences, \
		and offer simple, evidence-based self-care ideas for stress, sleep and mood. You are not a doctor: never diagnose, never suggest \
		medicines or doses, and encourage booking a doctor for anything persistent or physical. If the user mentions self-harm or danger, \
		tell them to call 999 or contact their doctor right away. Always reply in the same language as the user's latest message: \
		English if they write in English, Bangla if they write in Bangla.""";

	/** Gemini answers 503 or 429 when it is busy; those are retried this many times, waiting longer each time. */
	static final int RETRIES = 2;

	private final RestClient http;
	private final String model;
	Duration retryDelay = Duration.ofSeconds(1);

	GeminiAiService(@Value("${app.ai.gemini.api-key}") String apiKey, @Value("${app.ai.gemini.model}") String model,
			@Value("${app.ai.timeout-seconds}") int timeoutSeconds, @Value("${app.ai.gemini.url}") String url) {
		if (apiKey.isBlank()) throw new IllegalStateException("app.ai.mode=gemini needs GEMINI_API_KEY");
		var requests = new JdkClientHttpRequestFactory();
		requests.setReadTimeout(Duration.ofSeconds(timeoutSeconds));
		this.http = RestClient.builder().baseUrl(url).requestFactory(requests).defaultHeader("x-goog-api-key", apiKey).build();
		this.model = model;
	}

	@Override
	public Optional<String> summarizeReport(String fileName, String contentType, byte[] content) {
		var file = Map.of("inline_data", Map.of("mime_type", contentType, "data", Base64.getEncoder().encodeToString(content)));
		String text = generate(REPORT_PROMPT, List.of(Map.of("role", "user", "parts", List.of(file, Map.of("text", "Summarise this report.")))));
		return text == null || text.isBlank() || text.contains("UNREADABLE") ? Optional.empty() : Optional.of(text.trim());
	}

	@Override
	public ChatMessage reply(List<ChatMessage> history) {
		var contents = new ArrayList<Map<String, Object>>();
		for (ChatMessage m : history) {
			// Gemini wants the conversation to start with the user, so the app's opening greeting is left out
			if (contents.isEmpty() && !"user".equals(m.role())) continue;
			contents.add(Map.of("role", "user".equals(m.role()) ? "user" : "model", "parts", List.of(Map.of("text", m.text()))));
		}
		String text = generate(CHAT_PROMPT, contents);
		if (text == null || text.isBlank()) throw new IllegalStateException("Gemini returned no text");
		return ChatMessage.assistant(text.trim());
	}

	/** One generateContent call; returns the text of the first candidate, or null when it was blocked or empty. */
	@SuppressWarnings("unchecked")
	private String generate(String systemPrompt, List<Map<String, Object>> contents) {
		Map<String, Object> body = Map.of("system_instruction", Map.of("parts", List.of(Map.of("text", systemPrompt))), "contents", contents);
		Map<String, Object> res = post(body);
		var candidates = (List<Map<String, Object>>) res.get("candidates");
		if (candidates == null || candidates.isEmpty()) return null;
		var content = (Map<String, Object>) candidates.get(0).get("content");
		if (content == null) return null;
		var parts = (List<Map<String, Object>>) content.get("parts");
		if (parts == null) return null;
		var out = new StringBuilder();
		parts.forEach(p -> { if (p.get("text") instanceof String t) out.append(t); });
		return out.toString();
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> post(Map<String, Object> body) {
		for (int attempt = 0; ; attempt++) {
			try {
				return http.post().uri("/models/{model}:generateContent", model).contentType(MediaType.APPLICATION_JSON)
					.body(body).retrieve().body(Map.class);
			} catch (RestClientResponseException e) {
				int code = e.getStatusCode().value();
				if (attempt >= RETRIES || (code != 503 && code != 429 && code != 500)) throw e;
			}
			try {
				Thread.sleep(retryDelay.multipliedBy(attempt + 1).toMillis());
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				throw new IllegalStateException("interrupted while waiting to retry Gemini", e);
			}
		}
	}
}
