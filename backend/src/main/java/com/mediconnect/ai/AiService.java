package com.mediconnect.ai;

import java.util.List;
import java.util.Optional;

/** The AI provider. Results are assistive only; callers must work when it returns nothing. */
public interface AiService {

	/** A plain-language summary of a medical report, or empty when the service cannot read it. */
	Optional<String> summarizeReport(String fileName, String contentType, byte[] content);

	/** The next reply in a wellbeing chat. Crisis messages never reach this; the caller handles them. */
	ChatMessage reply(List<ChatMessage> history);
}
