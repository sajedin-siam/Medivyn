package com.mediconnect.appointment;

import com.mediconnect.account.AccountDtos.DoctorDto;
import com.mediconnect.account.CurrentUser;
import com.mediconnect.account.Doctor;
import com.mediconnect.account.DoctorRepository;
import com.mediconnect.account.Patient;
import com.mediconnect.account.Role;
import com.mediconnect.account.User;
import com.mediconnect.appointment.AppointmentDtos.AppointmentDto;
import com.mediconnect.appointment.AppointmentDtos.BookRequest;
import com.mediconnect.common.ApiException;
import com.mediconnect.notification.NotificationService;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AppointmentService {

	/** Bookable hours, local time; 13:00 is lunch. */
	static final int[] HOURS = {9, 10, 11, 12, 14, 15, 16, 17};

	private final AppointmentRepository appointments;
	private final DoctorRepository doctors;
	private final CurrentUser current;
	private final NotificationService notifications;
	private final ZoneId zone;

	AppointmentService(AppointmentRepository appointments, DoctorRepository doctors, CurrentUser current,
			NotificationService notifications, @Value("${app.zone}") ZoneId zone) {
		this.appointments = appointments;
		this.doctors = doctors;
		this.current = current;
		this.notifications = notifications;
		this.zone = zone;
	}

	@Transactional(readOnly = true)
	public List<DoctorDto> searchDoctors(String q) {
		String term = q == null ? "" : q.trim().toLowerCase();
		return doctors.findByStatusOrderByName(Doctor.Status.APPROVED).stream()
			.filter(d -> Stream.of(d.getName(), d.getSpecialty(), d.getDepartment()).anyMatch(s -> s.toLowerCase().contains(term)))
			.map(DoctorDto::of).toList();
	}

	/** The doctor's free times on a local date: fixed hours, not taken, not in the past. */
	@Transactional(readOnly = true)
	public List<Instant> freeSlots(String doctorId, LocalDate date) {
		Instant from = date.atStartOfDay(zone).toInstant();
		Set<Instant> taken = appointments.findByDoctorIdAndStatusNotAndDateTimeBetween(doctorId, Appointment.Status.CANCELLED, from, from.plusSeconds(86_400))
			.stream().map(Appointment::getDateTime).collect(Collectors.toSet());
		Instant now = Instant.now();
		return IntStream.of(HOURS).mapToObj(h -> date.atTime(h, 0).atZone(zone).toInstant())
			.filter(t -> !taken.contains(t) && t.isAfter(now)).toList();
	}

	@Transactional(readOnly = true)
	public List<DoctorDto> myDoctors() {
		var ids = appointments.findByPatientIdOrderByDateTime(current.as(Patient.class).getId()).stream().map(Appointment::getDoctorId).collect(Collectors.toSet());
		return doctors.findAllById(ids).stream().map(DoctorDto::of).toList();
	}

	@Transactional(readOnly = true)
	public List<AppointmentDto> list() {
		User u = current.get();
		var list = u.getRole() == Role.PATIENT ? appointments.findByPatientIdOrderByDateTime(u.getId()) : appointments.findByDoctorIdOrderByDateTime(u.getId());
		return list.stream().map(AppointmentDto::of).toList();
	}

	@Transactional
	public AppointmentDto book(BookRequest b) {
		Patient patient = current.as(Patient.class);
		// the row lock makes the double-booking check and the insert one step per doctor
		Doctor doc = doctors.lockById(b.doctorId()).filter(Doctor::isApproved).orElseThrow(() -> ApiException.notFound("Doctor not found"));
		if (appointments.existsByDoctorIdAndDateTimeAndStatusNot(doc.getId(), b.dateTime(), Appointment.Status.CANCELLED))
			throw ApiException.conflict("This time slot was just booked. Please choose another.");
		if (!freeSlots(doc.getId(), LocalDate.ofInstant(b.dateTime(), zone)).contains(b.dateTime()))
			throw ApiException.badRequest("Choose one of the offered times");
		String reason = b.reason().trim();
		Appointment appt = b.type() == Appointment.Type.ONLINE
			? new OnlineSession(patient.getId(), patient.getName(), doc.getId(), doc.getName(), doc.getSpecialty(), b.dateTime(), reason,
				"https://meet.jit.si/mediconnect-" + UUID.randomUUID())
			: new Appointment(patient.getId(), patient.getName(), doc.getId(), doc.getName(), doc.getSpecialty(), b.dateTime(), reason);
		appt = appointments.save(appt);
		notifications.notify(doc.getId(), "New appointment from " + patient.getName() + ".");
		return AppointmentDto.of(appt);
	}

	@Transactional
	public AppointmentDto cancel(String id) {
		Patient patient = current.as(Patient.class);
		Appointment a = appointments.findById(id).orElseThrow(ApiException::notFound);
		if (!a.getPatientId().equals(patient.getId())) throw ApiException.forbidden();
		a.cancel();
		notifications.notify(a.getDoctorId(), patient.getName() + " cancelled their appointment.");
		return AppointmentDto.of(a);
	}
}
