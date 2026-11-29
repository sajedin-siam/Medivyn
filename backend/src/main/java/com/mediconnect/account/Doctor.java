package com.mediconnect.account;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.math.BigDecimal;

@Entity
@DiscriminatorValue("DOCTOR")
public class Doctor extends User {

	public enum Status { PENDING, APPROVED }

	private String specialty;
	private String department;
	private String hospital;
	private BigDecimal fee;

	@Enumerated(EnumType.STRING)
	private Status status;

	protected Doctor() {
	}

	public Doctor(String id, String name, String email, String specialty, String department, String hospital, BigDecimal fee, Status status) {
		super(id, name, email);
		this.specialty = specialty;
		this.department = department;
		this.hospital = hospital;
		this.fee = fee;
		this.status = status;
	}

	@Override
	public Role getRole() {
		return Role.DOCTOR;
	}

	public boolean isApproved() {
		return status == Status.APPROVED;
	}

	public void approve() {
		status = Status.APPROVED;
	}

	public String getSpecialty() {
		return specialty;
	}

	public String getDepartment() {
		return department;
	}

	public String getHospital() {
		return hospital;
	}

	public BigDecimal getFee() {
		return fee;
	}

	public Status getStatus() {
		return status;
	}
}
