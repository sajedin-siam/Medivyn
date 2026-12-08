package com.mediconnect.report;

import com.mediconnect.account.CurrentUser;
import com.mediconnect.account.Patient;
import com.mediconnect.ai.AiService;
import com.mediconnect.common.ApiException;
import com.mediconnect.referral.HospitalRepository;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ReportService {

	private static final Logger log = LoggerFactory.getLogger(ReportService.class);

	public record ReportDto(String id, String patientId, String fileName, String fileType, Instant uploadedAt, String aiSummary, List<String> sentTo) {
		static ReportDto of(MedicalReport r) {
			return new ReportDto(r.getId(), r.getPatientId(), r.getFileName(), r.getFileType(), r.getUploadedAt(), r.getAiSummary(), List.copyOf(r.getSentTo()));
		}
	}

	private final MedicalReportRepository reports;
	private final HospitalRepository hospitals;
	private final ReportStorage storage;
	private final AiService ai;
	private final CurrentUser current;
	private final Set<String> allowedTypes;
	private final boolean externalSummaries;

	ReportService(MedicalReportRepository reports, HospitalRepository hospitals, ReportStorage storage, AiService ai, CurrentUser current,
			@Value("${app.reports.allowed-types}") Set<String> allowedTypes,
			@Value("${app.reports.external-summaries}") boolean externalSummaries) {
		this.reports = reports;
		this.hospitals = hospitals;
		this.storage = storage;
		this.ai = ai;
		this.current = current;
		this.allowedTypes = allowedTypes;
		this.externalSummaries = externalSummaries;
	}

	@Transactional(readOnly = true)
	public List<ReportDto> mine() {
		return reports.findByPatientIdOrderByUploadedAtDesc(current.as(Patient.class).getId()).stream().map(ReportDto::of).toList();
	}

	@Transactional
	public ReportDto upload(MultipartFile file) {
		Patient patient = current.as(Patient.class);
		if (file == null || file.isEmpty()) throw ApiException.badRequest("Choose a file to upload");
		if (!allowedTypes.contains(file.getContentType())) throw ApiException.badRequest("Upload a PDF, JPG or PNG file");
		byte[] content;
		try {
			content = file.getBytes();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		// keep only the base name: browsers on Windows may send a full path
		String name = file.getOriginalFilename() == null ? "report" : Path.of(file.getOriginalFilename().replace('\\', '/')).getFileName().toString();
		String key = storage.save(content);
		return ReportDto.of(reports.save(new MedicalReport(patient.getId(), name, file.getContentType(), Instant.now(), summarize(name, file.getContentType(), content), key)));
	}

	/** The summary is a bonus: if the AI service fails, the upload still succeeds without one. */
	// shortcut: the file goes to the AI as uploaded, name and IDs included, since a PDF or photo cannot be redacted without OCR; add OCR redaction before real patient data
	private String summarize(String name, String type, byte[] content) {
		if (!externalSummaries) return null;
		try {
			return ai.summarizeReport(name, type, content).orElse(null);
		} catch (RuntimeException e) {
			log.warn("AI report summary failed ({})", e.getClass().getSimpleName());
			return null;
		}
	}

	@Transactional
	public ReportDto send(String id, String hospitalId) {
		Patient patient = current.as(Patient.class);
		MedicalReport r = reports.findById(id).orElseThrow(ApiException::notFound);
		if (!r.getPatientId().equals(patient.getId())) throw ApiException.forbidden();
		var hospital = hospitals.findById(hospitalId == null ? "" : hospitalId).orElseThrow(() -> ApiException.notFound("Hospital not found"));
		r.sendTo(hospital.getName());
		return ReportDto.of(r);
	}

	/** Called when a hospital accepts a referral: it receives every report of that patient. */
	public void shareAllWith(String patientId, String hospitalName) {
		reports.findByPatientIdOrderByUploadedAtDesc(patientId).forEach(r -> r.sendTo(hospitalName));
	}
}
