package com.mediconnect.report;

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

	/** Names of the hospitals the report was sent to. */
	@ElementCollection(fetch = FetchType.EAGER)
	@OrderColumn
	private List<String> sentTo = new ArrayList<>();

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

	public void sendTo(String hospitalName) {
		if (!sentTo.contains(hospitalName)) sentTo.add(hospitalName);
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

	public List<String> getSentTo() {
		return sentTo;
	}
}
