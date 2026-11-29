package com.mediconnect.account;

import com.mediconnect.common.ApiException;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/** Talks to the Keycloak admin REST API as the mediconnect-backend service account. */
@Component
class RestKeycloakAdmin implements KeycloakAdmin {

	private final RestClient http;
	private final String realm;
	private final String clientId;
	private final String clientSecret;

	RestKeycloakAdmin(@Value("${app.keycloak.url}") String url, @Value("${app.keycloak.realm}") String realm,
			@Value("${app.keycloak.client-id}") String clientId, @Value("${app.keycloak.client-secret}") String clientSecret) {
		this.http = RestClient.create(url);
		this.realm = realm;
		this.clientId = clientId;
		this.clientSecret = clientSecret;
	}

	@Override
	public String createUser(String name, String email, String password, Role role) {
		var user = Map.of(
			"username", email, "email", email, "firstName", name, "enabled", true,
			"credentials", List.of(Map.of("type", "password", "value", password, "temporary", false)));
		String location;
		try {
			location = http.post().uri("/admin/realms/{realm}/users", realm).headers(h -> h.setBearerAuth(token()))
				.contentType(MediaType.APPLICATION_JSON).body(user).retrieve().toBodilessEntity()
				.getHeaders().getLocation().getPath();
		} catch (HttpClientErrorException.Conflict e) {
			throw ApiException.conflict("An account with this email already exists");
		}
		String id = location.substring(location.lastIndexOf('/') + 1);
		// new users get the realm's default roles, which include PATIENT; other roles must not carry it too
		if (role != Role.PATIENT) {
			mapRoles(HttpMethod.DELETE, id, "default-roles-" + realm);
			if (role != Role.DOCTOR) grantRole(id, role);
		}
		return id;
	}

	@Override
	public void grantRole(String userId, Role role) {
		mapRoles(HttpMethod.POST, userId, role.name());
	}

	@Override
	public void revokeRole(String userId, Role role) {
		mapRoles(HttpMethod.DELETE, userId, role.name());
	}

	private void mapRoles(HttpMethod method, String userId, String roleName) {
		String token = token();
		Map<?, ?> role = http.get().uri("/admin/realms/{realm}/roles/{role}", realm, roleName)
			.headers(h -> h.setBearerAuth(token)).retrieve().body(Map.class);
		http.method(method).uri("/admin/realms/{realm}/users/{id}/role-mappings/realm", realm, userId)
			.headers(h -> h.setBearerAuth(token)).contentType(MediaType.APPLICATION_JSON)
			.body(List.of(role)).retrieve().toBodilessEntity();
	}

	// shortcut: fetches a fresh service-account token per call; cache it until expiry if admin calls become frequent
	private String token() {
		var form = new LinkedMultiValueMap<String, String>();
		form.add("grant_type", "client_credentials");
		form.add("client_id", clientId);
		form.add("client_secret", clientSecret);
		Map<?, ?> body = http.post().uri("/realms/{realm}/protocol/openid-connect/token", realm)
			.contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form).retrieve().body(Map.class);
		return (String) body.get("access_token");
	}
}
