package com.mediconnect.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Runs GeminiAiService against a local fake of the Gemini REST API. */
class GeminiAiServiceTest {

	HttpServer server;
	final AtomicReference<String> lastRequest = new AtomicReference<>();
	final AtomicReference<String> lastPath = new AtomicReference<>();
	final AtomicReference<String> lastKey = new AtomicReference<>();
	volatile String reply;
	final java.util.concurrent.atomic.AtomicInteger busyAnswersLeft = new java.util.concurrent.atomic.AtomicInteger();

	@BeforeEach
	void start() throws IOException {
		server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/", ex -> {
			lastPath.set(ex.getRequestURI().getPath());
			lastKey.set(ex.getRequestHeaders().getFirst("x-goog-api-key"));
			lastRequest.set(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
			boolean busy = busyAnswersLeft.getAndDecrement() > 0;
			byte[] out = (busy ? "{\"error\":{\"code\":503}}" : reply).getBytes(StandardCharsets.UTF_8);
			ex.getResponseHeaders().add("Content-Type", "application/json");
			ex.sendResponseHeaders(busy ? 503 : 200, out.length);
			ex.getResponseBody().write(out);
			ex.close();
		});
		server.start();
	}

	@AfterEach
	void stop() {
		server.stop(0);
	}

	GeminiAiService service() {
		var s = new GeminiAiService("test-key", "gemini-test", 5, "http://127.0.0.1:" + server.getAddress().getPort());
		s.retryDelay = java.time.Duration.ofMillis(1);
		return s;
	}

	static String answer(String text) {
		return "{\"candidates\":[{\"content\":{\"role\":\"model\",\"parts\":[{\"text\":\"" + text + "\"}]}}]}";
	}

	@Test
	void chatSkipsTheOpeningGreetingAndMapsRoles() {
		reply = answer("Try a short walk.");
		var msg = service().reply(List.of(
			new ChatMessage("assistant", "Hi, how are you?", null),
			new ChatMessage("user", "I am stressed", null),
			new ChatMessage("assistant", "Tell me more.", null),
			new ChatMessage("user", "Work deadlines", null)));
		assertEquals("Try a short walk.", msg.text());
		assertEquals("assistant", msg.role());
		assertEquals("/models/gemini-test:generateContent", lastPath.get());
		assertEquals("test-key", lastKey.get());
		String body = lastRequest.get();
		assertFalse(body.contains("Hi, how are you?"), "greeting is not sent");
		assertTrue(body.contains("\"role\":\"model\"") && body.contains("system_instruction"));
	}

	@Test
	void reportSummarySendsTheFileAndTreatsUnreadableAsNoSummary() {
		reply = answer("Your blood count is normal.");
		assertEquals("Your blood count is normal.", service().summarizeReport("cbc.pdf", "application/pdf", new byte[] {1, 2, 3}).orElseThrow());
		assertTrue(lastRequest.get().contains("\"mime_type\":\"application/pdf\"") && lastRequest.get().contains("AQID"));

		reply = answer("UNREADABLE");
		assertTrue(service().summarizeReport("x.png", "image/png", new byte[] {1}).isEmpty());
		reply = "{\"candidates\":[]}";
		assertTrue(service().summarizeReport("x.png", "image/png", new byte[] {1}).isEmpty());
	}

	@Test
	void retriesWhileGeminiIsBusyThenGivesUp() {
		reply = answer("Breathe slowly.");
		busyAnswersLeft.set(GeminiAiService.RETRIES);
		assertEquals("Breathe slowly.", service().reply(List.of(new ChatMessage("user", "hi", null))).text());

		busyAnswersLeft.set(GeminiAiService.RETRIES + 1);
		org.junit.jupiter.api.Assertions.assertThrows(org.springframework.web.client.HttpServerErrorException.class,
			() -> service().reply(List.of(new ChatMessage("user", "hi", null))));
	}
}
