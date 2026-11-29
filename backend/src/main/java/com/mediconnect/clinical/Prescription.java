package com.mediconnect.clinical;

import jakarta.persistence.Embeddable;

@Embeddable
public class Prescription {

	private String medicine;
	private String dosage;
	private String duration;

	protected Prescription() {
	}

	public Prescription(String medicine, String dosage, String duration) {
		this.medicine = medicine;
		this.dosage = dosage;
		this.duration = duration;
	}

	public String getMedicine() {
		return medicine;
	}

	public String getDosage() {
		return dosage;
	}

	public String getDuration() {
		return duration;
	}
}
