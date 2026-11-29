package com.mediconnect.account;

/** The Keycloak realm roles; the token carries them and @PreAuthorize checks them. */
public enum Role {
	PATIENT, DOCTOR, DONOR, HOSPITAL_ADMIN
}
