package com.mediconnect.account;

import com.mediconnect.common.ApiException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/** The signed-in user, loaded from the token's subject. */
@Component
public class CurrentUser {

	private final UserRepository users;
	private final TransactionTemplate newTx;

	CurrentUser(UserRepository users, PlatformTransactionManager tx) {
		this.users = users;
		this.newTx = new TransactionTemplate(tx);
		this.newTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
	}

	public User get() {
		if (!(SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken auth))
			throw new ApiException(HttpStatus.UNAUTHORIZED, "Not signed in");
		return users.findById(auth.getToken().getSubject()).orElseGet(() -> provision(auth));
	}

	/** Loads the user as the given type, for endpoints whose role check already ran. */
	public <T extends User> T as(Class<T> type) {
		User u = get();
		if (!type.isInstance(u)) throw ApiException.forbidden();
		return type.cast(u);
	}

	/**
	 * First request of someone Keycloak created on its own, e.g. a Google sign-in: Keycloak gives every
	 * new account the PATIENT role, so they get a patient record here.
	 */
	private User provision(JwtAuthenticationToken auth) {
		var jwt = auth.getToken();
		boolean patient = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_PATIENT"));
		String email = jwt.getClaimAsString("email");
		if (!patient || email == null) throw ApiException.forbidden("Your account has no access yet");
		String name = jwt.getClaimAsString("name") != null ? jwt.getClaimAsString("name") : jwt.getClaimAsString("preferred_username");
		try {
			// own transaction: the dashboard fires several requests at once, and only one insert may win
			return newTx.execute(s -> users.save(new Patient(jwt.getSubject(), name, email)));
		} catch (DataIntegrityViolationException e) {
			return users.findById(jwt.getSubject())
				.orElseThrow(() -> ApiException.conflict("This email already belongs to another account"));
		}
	}
}
