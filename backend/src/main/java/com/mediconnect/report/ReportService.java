package com.mediconnect.report;

import com.mediconnect.account.CurrentUser;
import com.mediconnect.account.Patient;
import com.mediconnect.account.HospitalAdmin;
import com.mediconnect.account.UserRepository;
import com.mediconnect.referral.Hospital;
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

	public record ReportDto(String id, String patientId, String fileName, String fileType, Instant uploadedAt,
			String aiSummary, List<String> sentTo, boolean hasFile, String patientName) {
	}

	public record ReportFile(String name, String type, byte[] bytes) {
	}

	private final MedicalReportRepository reports;
	private final HospitalRepository hospitals;
	private final ReportStorage storage;
	private final AiService ai;
	private final CurrentUser current;
	private final UserRepository users;
	private final Set<String> allowedTypes;
	private final boolean externalSummaries;

	ReportService(MedicalReportRepository reports, HospitalRepository hospitals, ReportStorage storage, AiService ai, CurrentUser current, UserRepository users,
			@Value("${app.reports.allowed-types}") Set<String> allowedTypes,
			@Value("${app.reports.external-summaries}") boolean externalSummaries) {
		this.reports = reports;
		this.hospitals = hospitals;
		this.storage = storage;
		this.ai = ai;
		this.current = current;
		this.users = users;
		this.allowedTypes = allowedTypes;
		this.externalSummaries = externalSummaries;
	}

	@Transactional(readOnly = true)
	public List<ReportDto> mine() {
		return reports.findByPatientIdOrderByUploadedAtDesc(current.as(Patient.class).getId()).stream().map(r -> dto(r, null)).toList();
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
		return dto(reports.save(new MedicalReport(patient.getId(), name, file.getContentType(), Instant.now(), summarize(name, file.getContentType(), content), key)), null);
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
		if (r.getStorageKey() == null) throw ApiException.conflict("This report has no file to share");
		r.shareWith(hospital.getId());
		return dto(r, null);
	}

	/** A referral grants access only to files present when it is accepted. */
	public void shareAllWith(String patientId, String hospitalId) {
		reports.findByPatientIdOrderByUploadedAtDesc(patientId).stream()
			.filter(r -> r.getStorageKey() != null).forEach(r -> r.shareWith(hospitalId));
	}

	@Transactional(readOnly = true)
	public List<ReportDto> received() {
		String hospitalId = current.as(HospitalAdmin.class).getHospitalId();
		var shared = reports.findSharedWith(hospitalId);
		var names = new java.util.HashMap<String, String>();
		users.findAllById(shared.stream().map(MedicalReport::getPatientId).distinct().toList())
			.forEach(u -> names.put(u.getId(), u.getName()));
		return shared.stream().map(r -> dto(r, names.getOrDefault(r.getPatientId(), ""))).toList();
	}

	@Transactional(readOnly = true)
	public ReportFile file(String id) {
		var viewer = current.get();
		var report = reports.findById(id).orElseThrow(ApiException::notFound);
		boolean canRead = viewer instanceof Patient && viewer.getId().equals(report.getPatientId())
			|| viewer instanceof HospitalAdmin admin && report.getHospitalIds().contains(admin.getHospitalId());
		if (!canRead || report.getStorageKey() == null) throw ApiException.notFound();
		return new ReportFile(report.getFileName(), report.getFileType(), storage.read(report.getStorageKey()));
	}

	private ReportDto dto(MedicalReport r, String patientName) {
		var recipients = patientName == null
			? hospitals.findAllById(r.getHospitalIds()).stream().map(Hospital::getName).sorted().toList()
			: List.<String>of();
		return new ReportDto(r.getId(), r.getPatientId(), r.getFileName(), r.getFileType(), r.getUploadedAt(),
			r.getAiSummary(), recipients, r.getStorageKey() != null, patientName);
	}
}
