package com.mediconnect.ai;

import java.util.List;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * Sample answers, so development and demos never depend on an external provider (app.ai.mode=mock).
 * {@link GeminiAiService} is the real provider behind this same interface.
 */
@Service
@ConditionalOnProperty(name = "app.ai.mode", havingValue = "mock", matchIfMissing = true)
class MockAiService implements AiService {

	@Override
	public Optional<String> summarizeReport(String fileName, String contentType, byte[] content) {
		// images stand in for scans the service cannot read yet, so the UI's "no summary" state stays visible
		if (!"application/pdf".equals(contentType)) return Optional.empty();
		return Optional.of("Values are mostly within normal ranges. One marker is slightly elevated; discuss with your doctor.");
	}

	@Override
	public ChatMessage reply(List<ChatMessage> history) {
		String last = history.get(history.size() - 1).text().toLowerCase();
		if (last.matches("(?s).*(sleep|insomnia).*"))
			return ChatMessage.assistant("Trouble sleeping is common during stressful times. A fixed bedtime, less screen time in the last hour and avoiding caffeine after noon often help. If it lasts more than a few weeks, it is worth mentioning to your doctor.");
		if (last.matches("(?s).*(stress|anxious|anxiety|worried).*"))
			return ChatMessage.assistant("That sounds stressful. Slow breathing (in for 4, hold for 4, out for 6) can calm the body quickly. Writing down what is worrying you in your journal can also help. Do you want to talk about what is on your mind?");
		return ChatMessage.assistant("Thank you for sharing. I am here to listen. How has your mood been over the last few days?");
	}
}
