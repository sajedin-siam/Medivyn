package com.mediconnect.report;

import com.mediconnect.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Entity
public class MedicalReport extends BaseEntity {

	@Column(nullable = false)
	private String patientId;
	private String fileName;
	private String fileType;
	private Instant uploadedAt;
	@Column(length = 2000)
	private String aiSummary;
	/** Where the encrypted file is stored; null for demo rows that have no file. */
	private String storageKey;

	@ElementCollection
	@CollectionTable(name = "medical_report_hospital", joinColumns = @JoinColumn(name = "report_id"))
	@Column(name = "hospital_id", nullable = false)
	private Set<String> hospitalIds = new HashSet<>();

	protected MedicalReport() {
	}

	public MedicalReport(String patientId, String fileName, String fileType, Instant uploadedAt, String aiSummary, String storageKey) {
		this.patientId = patientId;
		this.fileName = fileName;
		this.fileType = fileType;
		this.uploadedAt = uploadedAt;
		this.aiSummary = aiSummary;
		this.storageKey = storageKey;
	}

	void shareWith(String hospitalId) {
		hospitalIds.add(hospitalId);
	}

	String getStorageKey() {
		return storageKey;
	}

	public String getPatientId() {
		return patientId;
	}

	public String getFileName() {
		return fileName;
	}

	public String getFileType() {
		return fileType;
	}

	public Instant getUploadedAt() {
		return uploadedAt;
	}

	public String getAiSummary() {
		return aiSummary;
	}

	Set<String> getHospitalIds() {
		return hospitalIds;
	}
}
