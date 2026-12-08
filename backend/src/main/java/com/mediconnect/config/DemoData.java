package com.mediconnect.config;

import com.mediconnect.account.Doctor;
import com.mediconnect.account.Donor;
import com.mediconnect.account.HospitalAdmin;
import com.mediconnect.account.Patient;
import com.mediconnect.account.UserRepository;
import com.mediconnect.admin.Department;
import com.mediconnect.admin.DepartmentRepository;
import com.mediconnect.appointment.Appointment;
import com.mediconnect.appointment.AppointmentRepository;
import com.mediconnect.appointment.OnlineSession;
import com.mediconnect.audit.AuditEntry;
import com.mediconnect.audit.AuditRepository;
import com.mediconnect.billing.Bill;
import com.mediconnect.billing.BillRepository;
import com.mediconnect.billing.PaymentType;
import com.mediconnect.blood.BloodGroup;
import com.mediconnect.blood.BloodRequest;
import com.mediconnect.blood.BloodRequestRepository;
import com.mediconnect.blood.DonorResponse;
import com.mediconnect.blood.DonorResponseRepository;
import com.mediconnect.clinical.MedicalRecord;
import com.mediconnect.clinical.MedicalRecordRepository;
import com.mediconnect.clinical.Prescription;
import com.mediconnect.common.BaseEntity;
import com.mediconnect.notification.Notification;
import com.mediconnect.notification.NotificationRepository;
import com.mediconnect.referral.Hospital;
import com.mediconnect.referral.HospitalRepository;
import com.mediconnect.referral.Referral;
import com.mediconnect.referral.ReferralRepository;
import com.mediconnect.report.MedicalReport;
import com.mediconnect.report.MedicalReportRepository;
import com.mediconnect.wellbeing.JournalEntry;
import com.mediconnect.wellbeing.JournalRepository;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * The frontend's mock data (frontend/src/mock/data.ts), loaded into an empty database when app.demo-data=true.
 * The ids match the demo users in keycloak/mediconnect-realm.json. All names and places are fictional.
 */
@Component
public class DemoData implements ApplicationRunner {

	private final UserRepository users;
	private final DepartmentRepository departments;
	private final AppointmentRepository appointments;
	private final MedicalRecordRepository records;
	private final BillRepository bills;
	private final MedicalReportRepository reports;
	private final HospitalRepository hospitals;
	private final ReferralRepository referrals;
	private final BloodRequestRepository bloodRequests;
	private final DonorResponseRepository donorResponses;
	private final JournalRepository journal;
	private final NotificationRepository notifications;
	private final AuditRepository audit;
	private final boolean enabled;
	private final ZoneId zone;

	DemoData(UserRepository users, DepartmentRepository departments, AppointmentRepository appointments, MedicalRecordRepository records, BillRepository bills,
			MedicalReportRepository reports, HospitalRepository hospitals, ReferralRepository referrals, BloodRequestRepository bloodRequests,
			DonorResponseRepository donorResponses, JournalRepository journal, NotificationRepository notifications, AuditRepository audit,
			@Value("${app.demo-data}") boolean enabled, @Value("${app.zone}") ZoneId zone) {
		this.users = users;
		this.departments = departments;
		this.appointments = appointments;
		this.records = records;
		this.bills = bills;
		this.reports = reports;
		this.hospitals = hospitals;
		this.referrals = referrals;
		this.bloodRequests = bloodRequests;
		this.donorResponses = donorResponses;
		this.journal = journal;
		this.notifications = notifications;
		this.audit = audit;
		this.enabled = enabled;
		this.zone = zone;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		if (enabled && users.count() == 0) seed();
	}

	/** Empties every table and loads the demo data again. Used by the test-only /test/reset endpoint. */
	@Transactional
	public void reset() {
		List<JpaRepository<?, ?>> all = List.of(users, departments, appointments, records, bills, reports, hospitals, referrals, bloodRequests,
			donorResponses, journal, notifications, audit);
		all.forEach(JpaRepository::deleteAll);
		all.forEach(JpaRepository::flush);
		seed();
	}

	private void seed() {
		String general = "MediConnect General Hospital";
		var donor = new Donor("n1", "Rafiq Islam", "donor@demo.test", BloodGroup.O_POS);
		donor.setLocation(23.7509, 90.3780);
		donor.setLastDonation(day(-150, 10));
		users.saveAll(List.of(
			new Patient("p1", "Ayesha Rahman", "patient@demo.test"),
			new Patient("p2", "Kamal Uddin", "kamal@demo.test"),
			new Patient("p3", "Sadia Akter", "sadia@demo.test"),
			doctor("d1", "Dr. Tanvir Hasan", "doctor@demo.test", "Cardiology", "Cardiology", 1000, Doctor.Status.APPROVED),
			doctor("d2", "Dr. Farhana Kabir", "farhana@demo.test", "Psychiatry", "Mental Health", 1200, Doctor.Status.APPROVED),
			doctor("d3", "Dr. Arif Chowdhury", "arif@demo.test", "Orthopedics", "Orthopedics", 900, Doctor.Status.APPROVED),
			doctor("d4", "Dr. Mehnaz Sultana", "mehnaz@demo.test", "Pediatrics", "Pediatrics", 800, Doctor.Status.APPROVED),
			doctor("d5", "Dr. Imran Hossain", "imran@demo.test", "Neurology", "Neurology", 1100, Doctor.Status.PENDING),
			donor,
			new HospitalAdmin("a1", "Nusrat Jahan", "admin@demo.test", "h1")));

		departments.saveAll(List.of(new Department("dep1", "Cardiology"), new Department("dep2", "Mental Health"), new Department("dep3", "Orthopedics"),
			new Department("dep4", "Pediatrics"), new Department("dep5", "Neurology")));

		var ap3 = new Appointment("p1", "Ayesha Rahman", "d1", "Dr. Tanvir Hasan", "Cardiology", day(-20, 10), "Palpitations");
		ap3.setStatus(Appointment.Status.COMPLETED);
		appointments.saveAll(List.of(
			withId("ap1", new Appointment("p1", "Ayesha Rahman", "d1", "Dr. Tanvir Hasan", "Cardiology", day(2, 11), "Chest discomfort after exercise")),
			withId("ap2", new OnlineSession("p1", "Ayesha Rahman", "d2", "Dr. Farhana Kabir", "Psychiatry", day(4, 16), "Follow-up on sleep and stress", "https://meet.jit.si/mediconnect-ap2")),
			withId("ap3", ap3),
			withId("ap4", new Appointment("p2", "Kamal Uddin", "d1", "Dr. Tanvir Hasan", "Cardiology", day(0, 15), "High blood pressure review")),
			withId("ap5", new OnlineSession("p3", "Sadia Akter", "d1", "Dr. Tanvir Hasan", "Cardiology", day(1, 12), "ECG results discussion", "https://meet.jit.si/mediconnect-ap5"))));

		records.save(withId("r1", new MedicalRecord("p1", "Ayesha Rahman", "d1", "Dr. Tanvir Hasan", day(-20, 10), "Benign palpitations, likely stress related",
			"Reduce caffeine. Review in 3 months if symptoms persist.", List.of(new Prescription("Propranolol 10 mg", "1 tablet when needed", "30 days")))));

		var b1 = new Bill("h1", "p1", "Ayesha Rahman", "Cardiology consultation", new BigDecimal(1000), day(-20, 10));
		b1.markPaid(PaymentType.MOBILE);
		bills.saveAll(List.of(withId("b1", b1),
			withId("b2", new Bill("h1", "p1", "Ayesha Rahman", "ECG test", new BigDecimal(600), day(-19, 10))),
			withId("b3", new Bill("h1", "p2", "Kamal Uddin", "Cardiology consultation", new BigDecimal(1000), day(-2, 10)))));

		reports.saveAll(List.of(
			withId("rep1", new MedicalReport("p1", "ecg-report.pdf", "application/pdf", day(-19, 10),
				"Sinus rhythm with occasional premature beats. No signs of ischemia. Heart rate within normal range.", null)),
			withId("rep2", new MedicalReport("p1", "blood-test.jpg", "image/jpeg", day(-30, 10), null, null))));

		hospitals.saveAll(List.of(
			new Hospital("h1", general, "Dhanmondi", 0, List.of("Cardiology", "Mental Health", "Orthopedics", "Pediatrics", "ICU"), Hospital.Capacity.AVAILABLE, true).at(23.7461, 90.3742),
			new Hospital("h2", "Northside Medical Center", "Uttara", 14.2, List.of("Cardiology", "Cardiac Surgery", "ICU"), Hospital.Capacity.LIMITED, true).at(23.8759, 90.3795),
			new Hospital("h3", "Lakeview Hospital", "Gulshan", 6.8, List.of("Cardiac Surgery", "Neurology", "ICU", "Oncology"), Hospital.Capacity.AVAILABLE, true).at(23.7925, 90.4078),
			new Hospital("h4", "Riverside Clinic", "Mohammadpur", 3.1, List.of("Pediatrics", "Orthopedics"), Hospital.Capacity.UNCONFIRMED, true).at(23.7662, 90.3589),
			new Hospital("h5", "Eastgate Hospital", "Rampura", 8.4, List.of("Oncology", "Neurology", "Dialysis"), Hospital.Capacity.AVAILABLE, false).at(23.7612, 90.4209)));

		var rf3 = new Referral("p1", "Ayesha Rahman", "d1", "Dr. Tanvir Hasan", "h2", "Northside Medical Center", "ICU", "Post-operative monitoring", day(-5, 10));
		rf3.respond(Referral.Status.DECLINED, "No ICU beds this week");
		referrals.saveAll(List.of(
			withId("rf1", new Referral("p2", "Kamal Uddin", "d1", "Dr. Tanvir Hasan", "h3", "Lakeview Hospital", "Cardiac Surgery",
				"Suspected valve disease, needs surgical opinion", day(-1, 10))),
			withId("rf2", new Referral("p3", "Sadia Akter", "ext1", "Dr. Lina Ahmed", "h1", general, "Cardiology",
				"Recurrent arrhythmia, needs specialist follow-up", day(-1, 10))),
			withId("rf3", rf3)));

		var br1 = new BloodRequest("p1", "Ayesha Rahman", BloodGroup.O_POS, 2, general, "Dhanmondi", true, hoursAgo(3)).atHospital("h1");
		br1.setCounts(6, 1, 2);
		var br2 = new BloodRequest("a1", "Nusrat Jahan (admin)", BloodGroup.B_NEG, 1, general, "Dhanmondi", false, day(-1, 10)).atHospital("h1");
		br2.setCounts(3, 0, 1);
		bloodRequests.saveAll(List.of(withId("br1", br1), withId("br2", br2)));
		donorResponses.saveAll(List.of(
			withId("da1", new DonorResponse("n1", "br1", BloodGroup.O_POS, 2, general, "Dhanmondi", true, DonorResponse.Answer.PENDING, hoursAgo(3))),
			withId("da0", new DonorResponse("n1", "brx", BloodGroup.O_POS, 1, "Riverside Clinic", "Mohammadpur", false, DonorResponse.Answer.DECLINED, day(-40, 10)))));

		journal.saveAll(List.of(
			withId("j1", new JournalEntry("p1", day(-6, 10), 2, "Could not sleep well. Work deadlines are piling up.", Set.of("d1", "d2"))),
			withId("j2", new JournalEntry("p1", day(-4, 10), 3, "A bit better today. Went for a walk in the evening.", Set.of("d1", "d2"))),
			withId("j3", new JournalEntry("p1", day(-2, 10), 4, "Talked with my sister for an hour. Felt lighter.", Set.of("d1", "d2"))),
			withId("j4", new JournalEntry("p1", day(-1, 10), 3, "Private note: nervous about the cardiology appointment.", Set.of()))));

		notifications.saveAll(List.of(
			new Notification("p1", "A donor accepted your O+ blood request.", hoursAgo(2), false),
			new Notification("p1", "New bill: ECG test (৳600).", day(-19, 10), true),
			new Notification("d1", "Northside Medical Center declined referral for Ayesha Rahman.", day(-4, 10), false),
			new Notification("n1", "Urgent: O+ blood needed at MediConnect General Hospital.", hoursAgo(3), false),
			new Notification("a1", "Dr. Imran Hossain registered and is waiting for approval.", day(-1, 10), false)));

		audit.saveAll(List.of(
			new AuditEntry("Nusrat Jahan", "Created bill", "Cardiology consultation (Kamal Uddin)", day(-2, 10)),
			new AuditEntry("Dr. Tanvir Hasan", "Recorded diagnosis", "Ayesha Rahman", day(-20, 10)),
			new AuditEntry("Ayesha Rahman", "Paid bill", "Cardiology consultation", day(-20, 10))));
	}

	private static Doctor doctor(String id, String name, String email, String specialty, String department, int fee, Doctor.Status status) {
		return new Doctor(id, name, email, specialty, department, "MediConnect General Hospital", new BigDecimal(fee), status);
	}

	private static <T extends BaseEntity> T withId(String id, T entity) {
		entity.setId(id);
		return entity;
	}

	private Instant day(int offset, int hour) {
		return LocalDate.now(zone).plusDays(offset).atTime(hour, 0).atZone(zone).toInstant();
	}

	private static Instant hoursAgo(int hours) {
		return Instant.now().minus(Duration.ofHours(hours));
	}
}
