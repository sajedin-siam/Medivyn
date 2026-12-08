package com.mediconnect.account;

import com.mediconnect.account.AccountDtos.RegisterRequest;
import com.mediconnect.account.AccountDtos.RegisterResponse;
import com.mediconnect.common.ApiException;
import com.mediconnect.notification.NotificationService;
import java.math.BigDecimal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class AccountService {

	private final UserRepository users;
	private final KeycloakAdmin keycloak;
	private final NotificationService notifications;
	private final String defaultHospital;

	AccountService(UserRepository users, KeycloakAdmin keycloak, NotificationService notifications,
			@Value("${app.default-hospital-name}") String defaultHospital) {
		this.users = users;
		this.keycloak = keycloak;
		this.notifications = notifications;
		this.defaultHospital = defaultHospital;
	}

	@Transactional
	public RegisterResponse register(RegisterRequest r) {
		String email = r.email().trim().toLowerCase();
		String name = r.name().trim();
		if (r.role() == Role.HOSPITAL_ADMIN) throw ApiException.badRequest("Choose patient, donor or doctor");
		if (r.role() == Role.DONOR && r.bloodGroup() == null) throw ApiException.badRequest("Donors must choose a blood group");
		if (r.role() == Role.DOCTOR && (r.specialty() == null || r.specialty().isBlank())) throw ApiException.badRequest("Enter your specialty");
		if (users.findByEmailIgnoreCase(email).isPresent()) throw ApiException.conflict("An account with this email already exists");

		String id = keycloak.createUser(name, email, r.password(), r.role());
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCompletion(int status) {
				if (status == STATUS_ROLLED_BACK) keycloak.discardUser(id);
			}
		});
		User user = switch (r.role()) {
			case PATIENT -> new Patient(id, name, email);
			case DONOR -> new Donor(id, name, email, r.bloodGroup());
			case DOCTOR -> new Doctor(id, name, email, r.specialty().trim(), r.specialty().trim(), defaultHospital, new BigDecimal(1000), Doctor.Status.PENDING);
			case HOSPITAL_ADMIN -> throw new IllegalStateException();
		};
		user.setPhone(r.phone());
		users.saveAndFlush(user);
		keycloak.enableUser(id);
		if (user instanceof Doctor) {
			users.findAdmins().forEach(a -> notifications.notify(a.getId(), name + " registered as a doctor and is waiting for approval."));
		}
		return new RegisterResponse(id, name, email, r.role(), user instanceof Doctor);
	}
}
