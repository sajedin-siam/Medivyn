package com.mediconnect.admin;

import com.mediconnect.account.AccountDtos.DoctorDto;
import com.mediconnect.account.CurrentUser;
import com.mediconnect.account.Doctor;
import com.mediconnect.account.DoctorRepository;
import com.mediconnect.account.HospitalAdmin;
import com.mediconnect.account.KeycloakAdmin;
import com.mediconnect.account.Role;
import com.mediconnect.appointment.Appointment;
import com.mediconnect.appointment.AppointmentRepository;
import com.mediconnect.audit.AuditService;
import com.mediconnect.billing.Bill;
import com.mediconnect.billing.BillRepository;
import com.mediconnect.blood.BloodRequest;
import com.mediconnect.blood.BloodRequestRepository;
import com.mediconnect.common.ApiException;
import com.mediconnect.referral.Referral;
import com.mediconnect.referral.ReferralRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.IntStream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminService {

	public record DepartmentDto(String id, String name, long doctorCount) {
	}

	public record WeekCount(String week, long count) {
	}

	public record Summary(long appointmentsThisMonth, BigDecimal revenuePaid, BigDecimal revenueUnpaid, long pendingDoctors,
			Map<Referral.Status, Long> referrals, long openBloodRequests, List<WeekCount> appointmentsByWeek) {
	}

	private static final DateTimeFormatter WEEK_LABEL = DateTimeFormatter.ofPattern("d MMM", Locale.UK);

	private final DoctorRepository doctors;
	private final DepartmentRepository departments;
	private final AppointmentRepository appointments;
	private final BillRepository bills;
	private final ReferralRepository referrals;
	private final BloodRequestRepository bloodRequests;
	private final KeycloakAdmin keycloak;
	private final CurrentUser current;
	private final AuditService audit;
	private final ZoneId zone;

	AdminService(DoctorRepository doctors, DepartmentRepository departments, AppointmentRepository appointments, BillRepository bills, ReferralRepository referrals,
			BloodRequestRepository bloodRequests, KeycloakAdmin keycloak, CurrentUser current, AuditService audit, @Value("${app.zone}") ZoneId zone) {
		this.doctors = doctors;
		this.departments = departments;
		this.appointments = appointments;
		this.bills = bills;
		this.referrals = referrals;
		this.bloodRequests = bloodRequests;
		this.keycloak = keycloak;
		this.current = current;
		this.audit = audit;
		this.zone = zone;
	}

	@Transactional(readOnly = true)
	public List<DoctorDto> doctors() {
		return doctors.findAllByOrderByName().stream().map(DoctorDto::of).toList();
	}

	@Transactional
	public DoctorDto approve(String id) {
		Doctor d = doctors.findById(id).orElseThrow(ApiException::notFound);
		if (d.isApproved()) throw ApiException.conflict(d.getName() + " is already approved");
		d.approve();
		keycloak.grantRole(d.getId(), Role.DOCTOR);
		audit.record(current.get().getName(), "Approved doctor", d.getName());
		return DoctorDto.of(d);
	}

	@Transactional
	public void removeDoctor(String id) {
		Doctor d = doctors.findById(id).orElseThrow(ApiException::notFound);
		// records and referrals keep the doctor's name, but booked visits would point at nobody
		long booked = appointments.countByDoctorIdAndStatus(d.getId(), Appointment.Status.BOOKED);
		if (booked > 0)
			throw ApiException.conflict(d.getName() + " still has " + booked + " booked appointment" + (booked > 1 ? "s" : "") + ". Cancel or move them first.");
		doctors.delete(d);
		if (d.isApproved()) keycloak.revokeRole(d.getId(), Role.DOCTOR);
		audit.record(current.get().getName(), "Removed doctor", d.getName());
	}

	@Transactional(readOnly = true)
	public List<DepartmentDto> departments() {
		return departments.findAllByOrderByName().stream()
			.map(dep -> new DepartmentDto(dep.getId(), dep.getName(), doctors.countByDepartmentAndStatus(dep.getName(), Doctor.Status.APPROVED))).toList();
	}

	@Transactional
	public DepartmentDto addDepartment(String name) {
		String n = name.trim();
		if (departments.existsByNameIgnoreCase(n)) throw ApiException.conflict("Department already exists");
		Department dep = departments.save(new Department(null, n));
		audit.record(current.get().getName(), "Created department", n);
		return new DepartmentDto(dep.getId(), n, 0);
	}

	@Transactional
	public void removeDepartment(String id) {
		departments.findById(id).ifPresent(dep -> {
			departments.delete(dep);
			audit.record(current.get().getName(), "Removed department", dep.getName());
		});
	}

	@Transactional(readOnly = true)
	public Summary summary() {
		HospitalAdmin admin = current.as(HospitalAdmin.class);
		var appts = appointments.findByStatusNot(Appointment.Status.CANCELLED);
		LocalDate today = LocalDate.now(zone);
		YearMonth month = YearMonth.from(today);
		long thisMonth = appts.stream().filter(a -> YearMonth.from(a.getDateTime().atZone(zone)).equals(month)).count();

		// four 7-day buckets: the three weeks before today, then today and the six days after it
		var weeks = IntStream.of(-21, -14, -7, 0).mapToObj(offset -> {
			Instant from = today.plusDays(offset).atStartOfDay(zone).toInstant();
			Instant to = today.plusDays(offset + 7).atStartOfDay(zone).toInstant();
			long n = appts.stream().filter(a -> !a.getDateTime().isBefore(from) && a.getDateTime().isBefore(to)).count();
			return new WeekCount(offset == 0 ? "This week" : today.plusDays(offset).format(WEEK_LABEL), n);
		}).toList();

		Map<Referral.Status, Long> refs = new EnumMap<>(Referral.Status.class);
		for (var s : Referral.Status.values()) refs.put(s, 0L);
		referrals.findByHospitalIdOrderByCreatedAtDesc(admin.getHospitalId()).forEach(r -> refs.merge(r.getStatus(), 1L, Long::sum));

		var all = bills.findByHospitalIdOrderByCreatedAtDesc(admin.getHospitalId());
		return new Summary(thisMonth, sum(all, Bill.Status.PAID), sum(all, Bill.Status.UNPAID), doctors.countByStatus(Doctor.Status.PENDING),
			refs, bloodRequests.countByHospitalIdAndStatus(admin.getHospitalId(), BloodRequest.Status.OPEN), weeks);
	}

	private static BigDecimal sum(List<Bill> bills, Bill.Status status) {
		return bills.stream().filter(b -> b.getStatus() == status).map(Bill::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
	}
}
