package com.mediconnect.clinical;

import com.mediconnect.account.CurrentUser;
import com.mediconnect.account.Doctor;
import com.mediconnect.account.Role;
import com.mediconnect.account.User;
import com.mediconnect.appointment.AppointmentRepository;
import com.mediconnect.audit.AuditService;
import com.mediconnect.common.ApiException;
import com.mediconnect.notification.NotificationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClinicalService {

	public record PrescriptionDto(@NotBlank(message = "Enter the medicine") @Size(max = 200) String medicine,
			@NotBlank(message = "Enter the dosage") @Size(max = 200) String dosage,
			@NotBlank(message = "Enter the duration") @Size(max = 100) String duration) {
	}

	public record RecordRequest(
		@NotBlank(message = "Enter the diagnosis") @Size(min = 3, max = 1000, message = "Enter the diagnosis") String diagnosis,
		@Size(max = 4000, message = "Keep the notes under 4000 characters") String notes,
		@NotNull @Size(max = 20) List<@Valid PrescriptionDto> prescriptions) {
	}

	public record RecordDto(String id, String patientId, String patientName, String doctorId, String doctorName, Instant date,
			String diagnosis, String notes, List<PrescriptionDto> prescriptions) {
		static RecordDto of(MedicalRecord r) {
			return new RecordDto(r.getId(), r.getPatientId(), r.getPatientName(), r.getDoctorId(), r.getDoctorName(), r.getDate(), r.getDiagnosis(), r.getNotes(),
				r.getPrescriptions().stream().map(p -> new PrescriptionDto(p.getMedicine(), p.getDosage(), p.getDuration())).toList());
		}
	}

	private final MedicalRecordRepository records;
	private final AppointmentRepository appointments;
	private final CurrentUser current;
	private final NotificationService notifications;
	private final AuditService audit;

	ClinicalService(MedicalRecordRepository records, AppointmentRepository appointments, CurrentUser current, NotificationService notifications, AuditService audit) {
		this.records = records;
		this.appointments = appointments;
		this.current = current;
		this.notifications = notifications;
		this.audit = audit;
	}

	/** A patient's own history, or the records a doctor wrote. */
	@Transactional(readOnly = true)
	public List<RecordDto> mine() {
		User u = current.get();
		var list = u.getRole() == Role.PATIENT ? records.findByPatientIdOrderByDateDesc(u.getId()) : records.findByDoctorIdOrderByDateDesc(u.getId());
		return list.stream().map(RecordDto::of).toList();
	}

	@Transactional(readOnly = true)
	public List<RecordDto> patientHistory(String patientId) {
		Doctor doc = current.as(Doctor.class);
		if (!appointments.existsByDoctorIdAndPatientId(doc.getId(), patientId)) throw ApiException.forbidden("Not your patient");
		return records.findByPatientIdOrderByDateDesc(patientId).stream().map(RecordDto::of).toList();
	}

	@Transactional
	public RecordDto record(String appointmentId, RecordRequest r) {
		Doctor doc = current.as(Doctor.class);
		var appt = appointments.findById(appointmentId).filter(a -> a.getDoctorId().equals(doc.getId())).orElseThrow(ApiException::notFound);
		appt.complete();
		var prescriptions = r.prescriptions().stream().map(p -> new Prescription(p.medicine().trim(), p.dosage().trim(), p.duration().trim())).toList();
		var rec = records.save(new MedicalRecord(appt.getPatientId(), appt.getPatientName(), doc.getId(), doc.getName(), Instant.now(),
			r.diagnosis().trim(), r.notes() == null ? "" : r.notes().trim(), prescriptions));
		notifications.notify(appt.getPatientId(), doc.getName() + " added a diagnosis and prescription to your history.");
		audit.record(doc.getName(), "Recorded diagnosis", appt.getPatientName());
		return RecordDto.of(rec);
	}
}
