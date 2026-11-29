package com.mediconnect.ai;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = {"app.ai.mode=gemini", "app.ai.gemini.api-key=test-key"})
@ActiveProfiles("test")
class AiModeTest {

	@Autowired
	AiService ai;

	@Test
	void geminiModeUsesGemini() {
		assertInstanceOf(GeminiAiService.class, ai);
	}
}
