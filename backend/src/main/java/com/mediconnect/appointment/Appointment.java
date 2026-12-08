package com.mediconnect.appointment;

import com.mediconnect.common.ApiException;
import com.mediconnect.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import java.time.Instant;

/** An in-person visit. {@link OnlineSession} is the video variant. */
@Entity
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "type")
@DiscriminatorValue("IN_PERSON")
public class Appointment extends BaseEntity {

	public enum Type { IN_PERSON, ONLINE }

	public enum Status { BOOKED, COMPLETED, CANCELLED }

	@Column(nullable = false)
	private String patientId;
	private String patientName;
	@Column(nullable = false)
	private String doctorId;
	private String doctorName;
	private String specialty;
	@Column(nullable = false)
	private Instant dateTime;
	@Column(length = 1000)
	private String reason;
	@Enumerated(EnumType.STRING)
	private Status status;

	protected Appointment() {
	}

	public Appointment(String patientId, String patientName, String doctorId, String doctorName, String specialty, Instant dateTime, String reason) {
		this.patientId = patientId;
		this.patientName = patientName;
		this.doctorId = doctorId;
		this.doctorName = doctorName;
		this.specialty = specialty;
		this.dateTime = dateTime;
		this.reason = reason;
		this.status = Status.BOOKED;
	}

	public Type getType() {
		return Type.IN_PERSON;
	}

	public String getMeetingLink() {
		return null;
	}

	public void cancel() {
		if (status != Status.BOOKED) throw ApiException.conflict("Only booked appointments can be cancelled");
		status = Status.CANCELLED;
	}

	public void complete() {
		if (status != Status.BOOKED) throw ApiException.conflict("Only booked appointments can be completed");
		status = Status.COMPLETED;
	}

	public void setStatus(Status status) {
		this.status = status;
	}

	public String getPatientId() {
		return patientId;
	}

	public String getPatientName() {
		return patientName;
	}

	public String getDoctorId() {
		return doctorId;
	}

	public String getDoctorName() {
		return doctorName;
	}

	public String getSpecialty() {
		return specialty;
	}

	public Instant getDateTime() {
		return dateTime;
	}

	public String getReason() {
		return reason;
	}

	public Status getStatus() {
		return status;
	}
}
