package com.mediconnect.referral;

import com.mediconnect.account.CurrentUser;
import com.mediconnect.account.Doctor;
import com.mediconnect.account.HospitalAdmin;
import com.mediconnect.account.Patient;
import com.mediconnect.account.User;
import com.mediconnect.account.UserRepository;
import com.mediconnect.appointment.AppointmentRepository;
import com.mediconnect.audit.AuditService;
import com.mediconnect.common.ApiException;
import com.mediconnect.notification.NotificationService;
import com.mediconnect.report.ReportService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReferralService {

	public record HospitalDto(String id, String name, String area, double distanceKm, List<String> services, Hospital.Capacity capacity, boolean acceptsReferrals) {
		static HospitalDto of(Hospital h) {
			return new HospitalDto(h.getId(), h.getName(), h.getArea(), h.getDistanceKm(), List.copyOf(h.getServices()), h.getCapacity(), h.isAcceptsReferrals());
		}
	}

	public record ReferralDto(String id, String patientId, String patientName, String fromDoctorId, String fromDoctor, String hospitalId, String hospitalName,
			String service, String reason, Referral.Status status, String responseNote, List<Referral.Clarification> clarifications, Instant createdAt) {
		static ReferralDto of(Referral r) {
			return new ReferralDto(r.getId(), r.getPatientId(), r.getPatientName(), r.getFromDoctorId(), r.getFromDoctor(), r.getHospitalId(), r.getHospitalName(),
				r.getService(), r.getReason(), r.getStatus(), r.getResponseNote(), r.getClarifications(), r.getCreatedAt());
		}
	}

	public record NewReferral(@NotBlank(message = "Choose a patient") String patientId,
			@NotBlank(message = "Choose a hospital") String hospitalId,
			@NotBlank(message = "Choose a service") String service,
			@NotBlank(message = "Enter the reason") @Size(max = 2000, message = "Keep the reason under 2000 characters") String reason) {
	}

	public record Answer(@NotNull(message = "Invalid status") Referral.Status status, @Size(max = 1000) String note) {
	}

	public record HospitalSettings(@NotNull @Size(max = 50) List<@NotBlank String> services, @NotNull(message = "Choose the capacity") Hospital.Capacity capacity,
			boolean acceptsReferrals) {
	}

	private final ReferralRepository referrals;
	private final HospitalRepository hospitals;
	private final UserRepository users;
	private final AppointmentRepository appointments;
	private final ReportService reports;
	private final CurrentUser current;
	private final NotificationService notifications;
	private final AuditService audit;

	ReferralService(ReferralRepository referrals, HospitalRepository hospitals, UserRepository users, AppointmentRepository appointments, ReportService reports,
			CurrentUser current, NotificationService notifications, AuditService audit) {
		this.referrals = referrals;
		this.hospitals = hospitals;
		this.users = users;
		this.appointments = appointments;
		this.reports = reports;
		this.current = current;
		this.notifications = notifications;
		this.audit = audit;
	}

	@Transactional(readOnly = true)
	public List<HospitalDto> hospitals(String service) {
		return hospitals.findAllByOrderByDistanceKm().stream()
			.filter(h -> service == null || service.isBlank() || h.offers(service)).map(HospitalDto::of).toList();
	}

	/** A doctor's sent referrals, or the ones an admin's hospital received. */
	@Transactional(readOnly = true)
	public List<ReferralDto> list() {
		User u = current.get();
		var list = u instanceof HospitalAdmin a ? referrals.findByHospitalIdOrderByCreatedAtDesc(a.getHospitalId()) : referrals.findByFromDoctorIdOrderByCreatedAtDesc(u.getId());
		return list.stream().map(ReferralDto::of).toList();
	}

	@Transactional
	public ReferralDto create(NewReferral r) {
		Doctor doc = current.as(Doctor.class);
		Hospital h = hospitals.findById(r.hospitalId()).orElseThrow(() -> ApiException.notFound("Hospital not found"));
		if (!h.isAcceptsReferrals()) throw ApiException.conflict(h.getName() + " is not accepting referrals");
		if (!h.offers(r.service())) throw ApiException.badRequest(h.getName() + " does not offer " + r.service());
		Patient patient = users.findById(r.patientId()).filter(Patient.class::isInstance).map(Patient.class::cast)
			.orElseThrow(() -> ApiException.notFound("Patient not found"));
		if (!appointments.hasCareRelationship(doc.getId(), patient.getId())) throw ApiException.forbidden("Not your patient");
		Referral ref = referrals.save(new Referral(patient.getId(), patient.getName(), doc.getId(), doc.getName(), h.getId(), h.getName(), r.service(), r.reason().trim(), Instant.now()));
		users.findAdmins().stream().filter(a -> h.getId().equals(a.getHospitalId()))
			.forEach(a -> notifications.notify(a.getId(), "New referral from " + doc.getName() + " for " + patient.getName() + " (" + r.service() + ")."));
		return ReferralDto.of(ref);
	}

	@Transactional
	public ReferralDto respond(String id, Answer a) {
		HospitalAdmin admin = current.as(HospitalAdmin.class);
		Referral ref = referrals.lockById(id).orElseThrow(ApiException::notFound);
		if (!ref.getHospitalId().equals(admin.getHospitalId())) throw ApiException.forbidden("This referral was sent to another hospital");
		String note = a.note() == null || a.note().isBlank() ? null : a.note().trim();
		ref.respond(a.status(), note);
		if (a.status() == Referral.Status.ACCEPTED) reports.shareAllWith(ref.getPatientId(), ref.getHospitalId());
		notifications.notify(ref.getFromDoctorId(), ref.getHospitalName() + " responded to the referral for " + ref.getPatientName() + ": "
			+ a.status().name().replace('_', ' ').toLowerCase() + ".");
		audit.record(admin.getName(), "Referral " + a.status().name().toLowerCase(), ref.getPatientName());
		return ReferralDto.of(ref);
	}

	@Transactional
	public ReferralDto followUp(String id, String note) {
		Doctor doctor = current.as(Doctor.class);
		Referral ref = referrals.lockById(id).filter(r -> doctor.getId().equals(r.getFromDoctorId()))
			.orElseThrow(ApiException::notFound);
		ref.provideInformation(note.trim());
		users.findAdmins().stream().filter(a -> ref.getHospitalId().equals(a.getHospitalId()))
			.forEach(a -> notifications.notify(a.getId(), doctor.getName() + " provided more information for a referral."));
		audit.record(doctor.getName(), "Updated referral", ref.getPatientName());
		return ReferralDto.of(ref);
	}

	/** Other hospitals with the same service, best capacity first, then nearest. */
	@Transactional(readOnly = true)
	public List<HospitalDto> alternatives(String id) {
		Doctor doc = current.as(Doctor.class);
		Referral ref = referrals.findById(id).filter(r -> doc.getId().equals(r.getFromDoctorId())).orElseThrow(ApiException::notFound);
		return hospitals.findAll().stream()
			.filter(h -> !h.getId().equals(ref.getHospitalId()) && h.isAcceptsReferrals() && h.offers(ref.getService()))
			.sorted(Comparator.comparing(Hospital::getCapacity).thenComparingDouble(Hospital::getDistanceKm))
			.map(HospitalDto::of).toList();
	}

	@Transactional(readOnly = true)
	public HospitalDto myHospital() {
		return HospitalDto.of(adminHospital());
	}

	@Transactional
	public HospitalDto updateMyHospital(HospitalSettings s) {
		Hospital h = adminHospital();
		h.update(s.services().stream().map(String::trim).distinct().toList(), s.capacity(), s.acceptsReferrals());
		audit.record(current.get().getName(), "Updated hospital services and capacity", h.getName());
		return HospitalDto.of(h);
	}

	private Hospital adminHospital() {
		return hospitals.findById(current.as(HospitalAdmin.class).getHospitalId()).orElseThrow(() -> ApiException.notFound("Hospital not found"));
	}
}
