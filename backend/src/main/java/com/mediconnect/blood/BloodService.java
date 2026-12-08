package com.mediconnect.blood;

import com.mediconnect.account.CurrentUser;
import com.mediconnect.account.Donor;
import com.mediconnect.account.DonorRepository;
import com.mediconnect.account.HospitalAdmin;
import com.mediconnect.referral.HospitalRepository;
import com.mediconnect.account.User;
import com.mediconnect.audit.AuditService;
import com.mediconnect.common.ApiException;
import com.mediconnect.notification.NotificationService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class BloodService {

	public record BloodRequestDto(String id, String requesterId, String requesterName, BloodGroup bloodGroup, int units, String hospital, String area,
			boolean urgent, BloodRequest.Status status, int notifiedDonors, int acceptedDonors, int remindersSent, int receivedUnits, Instant createdAt) {
		static BloodRequestDto of(BloodRequest r) {
			return new BloodRequestDto(r.getId(), r.getRequesterId(), r.getRequesterName(), r.getBloodGroup(), r.getUnits(), r.getHospital(), r.getArea(),
				r.isUrgent(), r.getStatus(), r.getNotifiedDonors(), r.getAcceptedDonors(), r.getRemindersSent(), r.getReceivedUnits(), r.getCreatedAt());
		}
	}

	/** What a donor sees. No requester, no other donors, no locations. */
	public record DonorAlertDto(String id, String requestId, BloodGroup bloodGroup, int units, String hospital, String area, boolean urgent,
			DonorResponse.Answer response, Instant createdAt) {
		static DonorAlertDto of(DonorResponse a) {
			return new DonorAlertDto(a.getId(), a.getRequestId(), a.getBloodGroup(), a.getUnits(), a.getHospital(), a.getArea(), a.isUrgent(), a.getResponse(), a.getCreatedAt());
		}
	}

	/** locationShared says whether a location is saved; the coordinates themselves are never returned. */
	public record DonorProfileDto(BloodGroup bloodGroup, boolean active, Instant lastDonation, Instant eligibleFrom, boolean locationShared) {
	}

	public record NewBloodRequest(@NotNull(message = "Choose a blood group") BloodGroup bloodGroup,
			@Min(value = 1, message = "At least 1 unit") @Max(value = 10, message = "At most 10 units per request") int units,
			@NotBlank(message = "Enter the hospital name") @Size(min = 3, max = 200, message = "Enter the hospital name") String hospital,
			@NotBlank(message = "Enter the area") @Size(min = 2, max = 120, message = "Enter the area") String area,
			boolean urgent) {
	}

	private final BloodRequestRepository requests;
	private final DonorResponseRepository responses;
	private final DonorRepository donors;
	private final HospitalRepository hospitals;
	private final MatchingStrategy matching;
	private final CurrentUser current;
	private final NotificationService notifications;
	private final AuditService audit;
	private final int recoveryDays;
	private final TransactionTemplate reminderTransaction;
	private final int maxReminders;
	private final long reminderIntervalSeconds;

	BloodService(BloodRequestRepository requests, DonorResponseRepository responses, DonorRepository donors, HospitalRepository hospitals, MatchingStrategy matching, CurrentUser current,
			NotificationService notifications, AuditService audit, PlatformTransactionManager transactionManager, @Value("${app.blood.recovery-period-days}") int recoveryDays,
			@Value("${app.blood.reminder.max-count}") int maxReminders, @Value("${app.blood.reminder.window-minutes}") int windowMinutes) {
		this.requests = requests;
		this.responses = responses;
		this.donors = donors;
		this.hospitals = hospitals;
		this.matching = matching;
		this.current = current;
		this.notifications = notifications;
		this.audit = audit;
		this.recoveryDays = recoveryDays;
		this.maxReminders = maxReminders;
		this.reminderIntervalSeconds = windowMinutes * 60L / Math.max(1, maxReminders);
		this.reminderTransaction = new TransactionTemplate(transactionManager);
	}

	@Transactional(readOnly = true)
	public List<BloodRequestDto> list() {
		User u = current.get();
		var list = u instanceof HospitalAdmin admin ? requests.findByHospitalIdOrderByCreatedAtDesc(admin.getHospitalId()) : requests.findByRequesterIdOrderByCreatedAtDesc(u.getId());
		return list.stream().map(BloodRequestDto::of).toList();
	}

	@Transactional
	public BloodRequestDto create(NewBloodRequest b) {
		User u = current.get();
		String hospitalId = null;
		String hospitalName = b.hospital().trim();
		String area = b.area().trim();
		String name = u.getName();
		if (u instanceof HospitalAdmin admin) {
			var hospital = hospitals.findById(admin.getHospitalId()).orElseThrow(ApiException::notFound);
			hospitalId = hospital.getId();
			hospitalName = hospital.getName();
			area = hospital.getArea();
			name += " (admin)";
		} else {
			var matches = hospitals.findByNameIgnoreCase(hospitalName);
			if (matches.size() == 1) hospitalId = matches.get(0).getId();
		}
		Instant now = Instant.now();
		BloodRequest req = requests.save(new BloodRequest(u.getId(), name, b.bloodGroup(), b.units(), hospitalName, area, b.urgent(), now)
			.atHospital(hospitalId));
		var matched = matching.match(req).stream().filter(d -> !d.getId().equals(u.getId())).toList();
		String text = (req.isUrgent() ? "Urgent: " : "") + req.getBloodGroup().label() + " blood needed at " + req.getHospital() + ".";
		matched.forEach(d -> {
			responses.save(DonorResponse.alert(d.getId(), req, now));
			notifications.notify(d.getId(), text);
		});
		req.setCounts(matched.size(), 0, 0);
		return BloodRequestDto.of(req);
	}

	@Transactional
	public BloodRequestDto cancel(String id) {
		User u = current.get();
		BloodRequest r = requests.lockById(id).orElseThrow(ApiException::notFound);
		if (u instanceof HospitalAdmin admin) {
			if (!admin.getHospitalId().equals(r.getHospitalId())) throw ApiException.notFound();
		} else if (!r.getRequesterId().equals(u.getId())) throw ApiException.forbidden();
		r.cancel();
		return BloodRequestDto.of(r);
	}

	public record DonationCandidate(String responseId, String donorName) {
	}

	@Transactional(readOnly = true)
	public List<DonationCandidate> candidates(String id) {
		HospitalAdmin admin = current.as(HospitalAdmin.class);
		BloodRequest r = requests.findById(id).orElseThrow(ApiException::notFound);
		if (!admin.getHospitalId().equals(r.getHospitalId())) throw ApiException.notFound();
		if (!r.isOpen()) return List.of();
		return responses.findByRequestIdAndResponse(id, DonorResponse.Answer.ACCEPTED).stream()
			.filter(a -> !a.hasDonated())
			.flatMap(a -> donors.findById(a.getDonorId()).filter(d -> !d.inRecovery(Instant.now()))
				.map(d -> new DonationCandidate(a.getId(), d.getName())).stream())
			.toList();
	}

	@Transactional
	public BloodRequestDto confirmDonation(String id, String responseId, int units) {
		HospitalAdmin admin = current.as(HospitalAdmin.class);
		BloodRequest r = requests.lockById(id).orElseThrow(ApiException::notFound);
		if (!admin.getHospitalId().equals(r.getHospitalId())) throw ApiException.notFound();
		DonorResponse response = responses.findById(responseId).filter(a -> id.equals(a.getRequestId())).orElseThrow(ApiException::notFound);
		Donor donor = donors.lockById(response.getDonorId()).orElseThrow(ApiException::notFound);
		Instant now = Instant.now();
		if (donor.inRecovery(now)) throw ApiException.conflict("This donor is already in recovery");
		r.receive(units);
		response.confirmDonation(units);
		donor.recordDonation(now, recoveryDays);
		notifications.notify(donor.getId(), "Thank you for donating! You are inactive until your recovery period ends.");
		audit.record(admin.getName(), "Confirmed donation", units + " units for " + r.getBloodGroup().label() + " request " + r.getId());
		return BloodRequestDto.of(r);
	}

	@Transactional(readOnly = true)
	public DonorProfileDto profile() {
		return profileOf(current.as(Donor.class));
	}

	@Transactional
	public DonorProfileDto setActive(boolean active) {
		Donor d = donors.lockById(current.id()).orElseThrow(ApiException::forbidden);
		d.setActive(active, Instant.now());
		return profileOf(d);
	}

	@Transactional
	public DonorProfileDto setLocation(double latitude, double longitude) {
		Donor d = donors.lockById(current.id()).orElseThrow(ApiException::forbidden);
		d.setLocation(latitude, longitude);
		return profileOf(d);
	}

	private static DonorProfileDto profileOf(Donor d) {
		Instant now = Instant.now();
		return new DonorProfileDto(d.getBloodGroup(), d.isActive(), d.getLastDonation(), d.inRecovery(now) ? d.getEligibleFrom() : null, d.hasLocation());
	}

	@Transactional(readOnly = true)
	public List<DonorAlertDto> alerts() {
		return responses.findByDonorIdOrderByCreatedAtDesc(current.as(Donor.class).getId()).stream().map(DonorAlertDto::of).toList();
	}

	@Transactional
	public DonorAlertDto respond(String alertId, DonorResponse.Answer answer) {
		String donorId = current.id();
		String requestId = responses.findRequestId(alertId, donorId).orElseThrow(ApiException::notFound);
		BloodRequest request = requests.lockById(requestId).orElseThrow(ApiException::notFound);
		if (!request.isOpen()) throw ApiException.conflict("This request is no longer open");
		DonorResponse alert = responses.findById(alertId).orElseThrow(ApiException::notFound);
		Donor donor = donors.lockById(donorId).orElseThrow(ApiException::forbidden);
		if (answer == DonorResponse.Answer.ACCEPTED && !donor.canDonate(Instant.now()))
			throw ApiException.conflict("You are currently unavailable to donate");
		alert.answer(answer);
		if (answer == DonorResponse.Answer.ACCEPTED) {
			request.donorAccepted();
			notifications.notify(request.getRequesterId(), "A donor accepted your " + request.getBloodGroup().label() + " blood request. Reminders have stopped.");
		}
		return DonorAlertDto.of(alert);
	}

	@Scheduled(fixedDelay = 60_000, initialDelay = 60_000)
	public void sendReminders() {
		Instant now = Instant.now();
		requests.findDueReminderIds(now.minusSeconds(reminderIntervalSeconds), maxReminders)
			.forEach(id -> reminderTransaction.executeWithoutResult(status -> {
				var request = requests.lockById(id);
				if (request.isEmpty() || !request.get().reminderDue(now, maxReminders, reminderIntervalSeconds)) return;
				var r = request.get();
				String text = "Reminder: " + r.getBloodGroup().label() + " blood is still needed at " + r.getHospital() + ".";
				responses.findByRequestIdAndResponse(r.getId(), DonorResponse.Answer.PENDING)
					.forEach(a -> notifications.notify(a.getDonorId(), text));
				r.reminderSent(now);
			}));
	}
}
