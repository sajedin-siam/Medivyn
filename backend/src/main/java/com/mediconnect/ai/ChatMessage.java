package com.mediconnect.ai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ChatMessage(
	@Pattern(regexp = "user|assistant", message = "Unknown message role") String role,
	@NotBlank(message = "Messages cannot be empty") @Size(max = 2000, message = "Keep each message under 2000 characters") String text,
	Boolean distress) {

	public static ChatMessage assistant(String text) {
		return new ChatMessage("assistant", text, null);
	}
}
