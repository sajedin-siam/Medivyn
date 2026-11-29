package com.mediconnect.account;

/** The Keycloak admin calls the app needs: accounts are created there, and roles decide what a token may do. */
public interface KeycloakAdmin {

	/** Creates the login with the role the account starts with (none for a doctor awaiting approval); returns the Keycloak user id. */
	String createUser(String name, String email, String password, Role role);

	void grantRole(String userId, Role role);

	void revokeRole(String userId, Role role);
}
