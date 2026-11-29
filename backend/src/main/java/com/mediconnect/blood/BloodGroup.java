package com.mediconnect.blood;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import java.util.Arrays;

public enum BloodGroup {
	A_POS("A+"), A_NEG("A-"), B_POS("B+"), B_NEG("B-"), AB_POS("AB+"), AB_NEG("AB-"), O_POS("O+"), O_NEG("O-");

	private final String label;

	BloodGroup(String label) {
		this.label = label;
	}

	@JsonValue
	public String label() {
		return label;
	}

	@JsonCreator
	public static BloodGroup of(String label) {
		return Arrays.stream(values()).filter(g -> g.label.equals(label)).findFirst()
			.orElseThrow(() -> new IllegalArgumentException("Unknown blood group " + label));
	}

	private String abo() {
		return label.substring(0, label.length() - 1);
	}

	private boolean positive() {
		return label.endsWith("+");
	}

	/** Red cell compatibility: O gives to all, AB receives from all, and Rh-negative patients need Rh-negative blood. */
	public boolean canDonateTo(BloodGroup recipient) {
		boolean abo = abo().equals("O") || abo().equals(recipient.abo()) || recipient.abo().equals("AB");
		return abo && (!positive() || recipient.positive());
	}

	/** Stored as "A+" etc., the same text the API uses. */
	@jakarta.persistence.Converter
	public static class Converter implements AttributeConverter<BloodGroup, String> {
		@Override
		public String convertToDatabaseColumn(BloodGroup g) {
			return g == null ? null : g.label;
		}

		@Override
		public BloodGroup convertToEntityAttribute(String s) {
			return s == null ? null : of(s);
		}
	}
}
