package com.mediconnect.ai;

import java.util.regex.Pattern;

/** Removes personal details from text before it leaves for an outside AI provider. */
public final class Redactor {

	private static final Pattern EMAIL = Pattern.compile("[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+");
	/** Phone numbers and ID numbers (NID, passport, MRN): 8 or more digits, optionally split by single spaces or dashes. */
	private static final Pattern NUMBER = Pattern.compile("\\+?\\d(?:[\\s-]?\\d){7,}");

	private Redactor() {
	}

	/** The text with emails, long numbers and every part of the person's name (3+ letters) replaced by placeholders. */
	public static String redact(String text, String personName) {
		String out = EMAIL.matcher(text).replaceAll("[email]");
		out = NUMBER.matcher(out).replaceAll("[number]");
		if (personName == null) return out;
		for (String part : personName.trim().split("\\s+")) {
			if (part.length() < 3) continue;
			out = Pattern.compile("(?<!\\w)" + Pattern.quote(part) + "(?!\\w)", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CHARACTER_CLASS)
				.matcher(out).replaceAll("[name]");
		}
		return out;
	}
}
