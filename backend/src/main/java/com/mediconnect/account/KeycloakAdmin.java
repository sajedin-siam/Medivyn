package com.mediconnect.account;

/** The Keycloak admin calls the app needs: accounts are created there, and roles decide what a token may do. */
public interface KeycloakAdmin {

	/** Stages a disabled identity with its initial roles and returns its Keycloak user ID. */
	String createUser(String name, String email, String password, Role role);

	void enableUser(String userId);

	/** Discards an identity created by a registration that failed. */
	void discardUser(String userId);

	void grantRole(String userId, Role role);

	void revokeRole(String userId, Role role);
}
