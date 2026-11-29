package com.mediconnect.account;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("PATIENT")
public class Patient extends User {

	protected Patient() {
	}

	public Patient(String id, String name, String email) {
		super(id, name, email);
	}

	@Override
	public Role getRole() {
		return Role.PATIENT;
	}
}
