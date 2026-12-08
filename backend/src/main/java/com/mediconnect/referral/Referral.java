package com.mediconnect.referral;

import com.mediconnect.common.ApiException;
import com.mediconnect.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
public class Referral extends BaseEntity {

	public enum Status { PENDING, ACCEPTED, DECLINED, MORE_INFO_NEEDED }

	@Column(nullable = false)
	private String patientId;
	private String patientName;
	private String fromDoctorId;
	private String fromDoctor;
	@Column(nullable = false)
	private String hospitalId;
	private String hospitalName;
	private String service;
	@Column(length = 2000)
	private String reason;
	@Enumerated(EnumType.STRING)
	private Status status;
	@Column(length = 1000)
	private String responseNote;
	private Instant createdAt;

	@Embeddable
	public record Clarification(@Column(name = "request_note", length = 1000) String request,
			@Column(name = "reply_note", length = 1000, nullable = false) String reply) {
	}

	@ElementCollection
	@CollectionTable(name = "referral_clarification", joinColumns = @JoinColumn(name = "referral_id"))
	@OrderColumn(name = "position")
	private List<Clarification> clarifications = new ArrayList<>();

	protected Referral() {
	}

	public Referral(String patientId, String patientName, String fromDoctorId, String fromDoctor, String hospitalId, String hospitalName,
			String service, String reason, Instant createdAt) {
		this.patientId = patientId;
		this.patientName = patientName;
		this.fromDoctorId = fromDoctorId;
		this.fromDoctor = fromDoctor;
		this.hospitalId = hospitalId;
		this.hospitalName = hospitalName;
		this.service = service;
		this.reason = reason;
		this.status = Status.PENDING;
		this.createdAt = createdAt;
	}

	public void respond(Status answer, String note) {
		if (status != Status.PENDING) throw ApiException.conflict("This referral has already been answered");
		if (answer == null || answer == Status.PENDING) throw ApiException.badRequest("Invalid status");
		status = answer;
		responseNote = note;
	}

	void provideInformation(String note) {
		if (status != Status.MORE_INFO_NEEDED) throw ApiException.conflict("This referral is not waiting for information");
		clarifications.add(new Clarification(responseNote, note));
		responseNote = null;
		status = Status.PENDING;
	}

	List<Clarification> getClarifications() {
		return List.copyOf(clarifications);
	}

	public String getPatientId() {
		return patientId;
	}

	public String getPatientName() {
		return patientName;
	}

	public String getFromDoctorId() {
		return fromDoctorId;
	}

	public String getFromDoctor() {
		return fromDoctor;
	}

	public String getHospitalId() {
		return hospitalId;
	}

	public String getHospitalName() {
		return hospitalName;
	}

	public String getService() {
		return service;
	}

	public String getReason() {
		return reason;
	}

	public Status getStatus() {
		return status;
	}

	public String getResponseNote() {
		return responseNote;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
