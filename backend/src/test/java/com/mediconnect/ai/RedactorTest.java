package com.mediconnect.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class RedactorTest {

	@Test
	void removesNameEmailPhoneAndIdNumbers() {
		assertEquals("I am [name] [name], mail [email], call [number] or [number]. NID [number].",
			Redactor.redact("I am rahim Uddin, mail rahim.u@gmail.com, call +8801712345678 or 017-1234-5678. NID 1990123456789.", "Md Rahim Uddin"));
	}

	@Test
	void keepsOrdinaryNumbersAndWordsContainingTheName() {
		assertEquals("BP 120/80, 10000 steps, slept 6 hours. Abrahim is my friend.",
			Redactor.redact("BP 120/80, 10000 steps, slept 6 hours. Abrahim is my friend.", "Rahim"));
		assertEquals("no name", Redactor.redact("no name", null));
	}
}
