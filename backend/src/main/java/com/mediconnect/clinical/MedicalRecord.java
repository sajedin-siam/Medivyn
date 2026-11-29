package com.mediconnect.clinical;

import com.mediconnect.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.OrderColumn;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
public class MedicalRecord extends BaseEntity {

	@Column(nullable = false)
	private String patientId;
	private String patientName;
	@Column(nullable = false)
	private String doctorId;
	private String doctorName;
	@Column(name = "record_date")
	private Instant date;
	@Column(length = 1000)
	private String diagnosis;
	@Column(length = 4000)
	private String notes;

	@ElementCollection(fetch = FetchType.EAGER)
	@OrderColumn
	private List<Prescription> prescriptions = new ArrayList<>();

	protected MedicalRecord() {
	}

	public MedicalRecord(String patientId, String patientName, String doctorId, String doctorName, Instant date, String diagnosis, String notes, List<Prescription> prescriptions) {
		this.patientId = patientId;
		this.patientName = patientName;
		this.doctorId = doctorId;
		this.doctorName = doctorName;
		this.date = date;
		this.diagnosis = diagnosis;
		this.notes = notes;
		this.prescriptions = new ArrayList<>(prescriptions);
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

	public Instant getDate() {
		return date;
	}

	public String getDiagnosis() {
		return diagnosis;
	}

	public String getNotes() {
		return notes;
	}

	public List<Prescription> getPrescriptions() {
		return prescriptions;
	}
}
