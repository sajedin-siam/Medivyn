package com.mediconnect.billing;

import com.mediconnect.common.ApiException;
import com.mediconnect.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
public class Bill extends BaseEntity {

	public enum Status { UNPAID, PAID }

	@Column(nullable = false)
	private String patientId;
	private String hospitalId;
	private String patientName;
	private String description;
	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal amount;
	@Enumerated(EnumType.STRING)
	private Status status;
	private Instant createdAt;
	@Enumerated(EnumType.STRING)
	private PaymentType paidWith;

	protected Bill() {
	}

	public Bill(String hospitalId, String patientId, String patientName, String description, BigDecimal amount, Instant createdAt) {
		this.patientId = patientId;
		this.hospitalId = hospitalId;
		this.patientName = patientName;
		this.description = description;
		this.amount = amount;
		this.status = Status.UNPAID;
		this.createdAt = createdAt;
	}

	public void markPaid(PaymentType with) {
		if (status == Status.PAID) throw ApiException.conflict("This bill is already paid");
		status = Status.PAID;
		paidWith = with;
	}

	public boolean isPaid() {
		return status == Status.PAID;
	}

	public String getHospitalId() {
		return hospitalId;
	}

	public String getPatientId() {
		return patientId;
	}

	public String getPatientName() {
		return patientName;
	}

	public String getDescription() {
		return description;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public Status getStatus() {
		return status;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public PaymentType getPaidWith() {
		return paidWith;
	}
}
