package com.mediconnect.billing;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.mediconnect.account.AccountDtos.UserDto;
import com.mediconnect.account.CurrentUser;
import com.mediconnect.account.Patient;
import com.mediconnect.account.HospitalAdmin;
import com.mediconnect.account.User;
import com.mediconnect.account.UserRepository;
import com.mediconnect.audit.AuditService;
import com.mediconnect.common.ApiException;
import com.mediconnect.notification.NotificationService;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BillingService {

	public record BillDto(String id, String patientId, String patientName, String description, BigDecimal amount, Bill.Status status,
			Instant createdAt, PaymentType paidWith) {
		static BillDto of(Bill b) {
			return new BillDto(b.getId(), b.getPatientId(), b.getPatientName(), b.getDescription(), b.getAmount(), b.getStatus(), b.getCreatedAt(), b.getPaidWith());
		}
	}

	/** The bill plus, for card and bKash, the gateway page the browser should open. */
	public record PayResult(@JsonUnwrapped BillDto bill, String redirectUrl) {
	}

	public record NewBill(@NotBlank(message = "Choose a patient") String patientId,
			@NotBlank(message = "Describe the service") @Size(min = 3, max = 255, message = "Use 3 to 255 characters to describe the service") String description,
			@NotNull(message = "Enter the amount") @DecimalMin(value = "0.01", message = "Amount must be more than 0") @Digits(integer = 10, fraction = 2) BigDecimal amount) {
	}

	public record PayRequest(@NotNull(message = "Choose a payment method") PaymentType method) {
	}

	private final BillRepository bills;
	private final UserRepository users;
	private final CurrentUser current;
	private final NotificationService notifications;
	private final AuditService audit;
	private final Map<PaymentType, PaymentMethod> methods = new EnumMap<>(PaymentType.class);

	BillingService(BillRepository bills, UserRepository users, CurrentUser current, NotificationService notifications, AuditService audit, List<PaymentMethod> methods) {
		this.bills = bills;
		this.users = users;
		this.current = current;
		this.notifications = notifications;
		this.audit = audit;
		methods.forEach(m -> this.methods.put(m.type(), m));
	}

	@Transactional(readOnly = true)
	public List<BillDto> list() {
		User u = current.get();
		var list = u instanceof HospitalAdmin admin ? bills.findByHospitalIdOrderByCreatedAtDesc(admin.getHospitalId()) : bills.findByPatientIdOrderByCreatedAtDesc(u.getId());
		return list.stream().map(BillDto::of).toList();
	}

	@Transactional(readOnly = true)
	public List<UserDto> patients() {
		return users.findPatientsAtHospital(current.as(HospitalAdmin.class).getHospitalId(), null).stream().map(UserDto::of).toList();
	}

	@Transactional
	public BillDto create(NewBill b) {
		HospitalAdmin admin = current.as(HospitalAdmin.class);
		Patient patient = users.findPatientsAtHospital(admin.getHospitalId(), b.patientId()).stream().findFirst()
			.orElseThrow(() -> ApiException.notFound("Patient not found"));
		Bill bill = bills.save(new Bill(admin.getHospitalId(), patient.getId(), patient.getName(), b.description().trim(), b.amount(), Instant.now()));
		notifications.notify(patient.getId(), "New bill: " + bill.getDescription() + " (৳" + bill.getAmount().stripTrailingZeros().toPlainString() + ").");
		audit.record(admin.getName(), "Created bill", bill.getDescription() + " (" + patient.getName() + ")");
		return BillDto.of(bill);
	}

	@Transactional
	public PayResult pay(String id, PaymentType type) {
		Patient patient = current.as(Patient.class);
		Bill bill = bills.findById(id).orElseThrow(ApiException::notFound);
		if (!bill.getPatientId().equals(patient.getId())) throw ApiException.forbidden();
		if (bill.isPaid()) throw ApiException.conflict("This bill is already paid");
		PaymentMethod method = methods.get(type);
		if (method == null) throw ApiException.badRequest("Pay this bill at the hospital counter");
		String redirect = method.pay(bill);
		if (bill.isPaid()) audit.record(patient.getName(), "Paid bill", bill.getDescription());
		return new PayResult(BillDto.of(bill), redirect);
	}

	@Transactional
	public BillDto markPaidCash(String id) {
		HospitalAdmin admin = current.as(HospitalAdmin.class);
		Bill bill = bills.findById(id).orElseThrow(ApiException::notFound);
		if (!admin.getHospitalId().equals(bill.getHospitalId())) throw ApiException.notFound();
		bill.markPaid(PaymentType.CASH);
		audit.record(admin.getName(), "Marked bill paid (cash)", bill.getDescription() + " (" + bill.getPatientName() + ")");
		return BillDto.of(bill);
	}
}
