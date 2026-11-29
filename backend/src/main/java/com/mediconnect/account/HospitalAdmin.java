package com.mediconnect.account;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("HOSPITAL_ADMIN")
public class HospitalAdmin extends User {

	/** The hospital whose referrals and settings this admin manages. */
	private String hospitalId;

	protected HospitalAdmin() {
	}

	public HospitalAdmin(String id, String name, String email, String hospitalId) {
		super(id, name, email);
		this.hospitalId = hospitalId;
	}

	@Override
	public Role getRole() {
		return Role.HOSPITAL_ADMIN;
	}

	public String getHospitalId() {
		return hospitalId;
	}
}
