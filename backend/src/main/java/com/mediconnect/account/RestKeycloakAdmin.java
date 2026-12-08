package com.mediconnect.account;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.mediconnect.common.ApiException;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Talks to the Keycloak admin REST API as the mediconnect-backend service account. */
@Component
class RestKeycloakAdmin implements KeycloakAdmin {

	private static final Logger log = LoggerFactory.getLogger(RestKeycloakAdmin.class);

	private final RestClient http;
	private final String realm;
	private final String clientId;
	private final String clientSecret;

	RestKeycloakAdmin(@Value("${app.keycloak.url}") String url, @Value("${app.keycloak.realm}") String realm,
			@Value("${app.keycloak.client-id}") String clientId, @Value("${app.keycloak.client-secret}") String clientSecret) {
		var requestFactory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
		requestFactory.setReadTimeout(Duration.ofSeconds(10));
		this.http = RestClient.builder().baseUrl(url).requestFactory(requestFactory).build();
		this.realm = realm;
		this.clientId = clientId;
		this.clientSecret = clientSecret;
	}

	@Override
	public String createUser(String name, String email, String password, Role role) {
		String username = "mediconnect-registration-" + UUID.randomUUID();
		var user = Map.of(
			"username", username, "email", email, "firstName", name, "enabled", false,
			"credentials", List.of(Map.of("type", "password", "value", password, "temporary", false)));
		String location;
		try {
			var created = http.post().uri("/admin/realms/{realm}/users", realm).headers(h -> h.setBearerAuth(token()))
				.contentType(MediaType.APPLICATION_JSON).body(user).retrieve().toBodilessEntity()
				.getHeaders().getLocation();
			if (created == null) throw new RestClientException("Keycloak returned no new user location");
			location = created.getPath();
		} catch (HttpClientErrorException.Conflict e) {
			throw ApiException.conflict("An account with this email already exists");
		} catch (RestClientException e) {
			discardUnconfirmedUser(username);
			throw e;
		}
		String id = location.substring(location.lastIndexOf('/') + 1);
		// The realm defaults give patients their role. Doctors and donors need different roles.
		try {
			if (role != Role.PATIENT) {
				mapRoles(HttpMethod.DELETE, id, "default-roles-" + realm);
				if (role != Role.DOCTOR) grantRole(id, role);
			}
			return id;
		} catch (RuntimeException e) {
			discardUser(id);
			throw e;
		}
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	private record StagedIdentity(String id, String username, Boolean enabled) {
	}

	private void discardUnconfirmedUser(String username) {
		try {
			var matches = http.get().uri("/admin/realms/{realm}/users?username={username}&exact=true", realm, username)
				.headers(h -> h.setBearerAuth(token())).retrieve().body(new ParameterizedTypeReference<List<StagedIdentity>>() {});
			if (matches != null) {
				var staged = matches.stream().filter(u -> username.equals(u.username()) && Boolean.FALSE.equals(u.enabled())).findFirst();
				if (staged.isPresent()) {
					discardUser(staged.get().id());
					return;
				}
			}
		} catch (RestClientException e) {
			log.warn("Unable to check unconfirmed Keycloak registration {} ({})", username, e.getClass().getSimpleName());
			return;
		}
		log.info("No disabled identity found for unconfirmed Keycloak registration {}", username);
	}

	@Override
	public void enableUser(String userId) {
		http.put().uri("/admin/realms/{realm}/users/{id}", realm, userId)
			.headers(h -> h.setBearerAuth(token())).contentType(MediaType.APPLICATION_JSON)
			.body(Map.of("enabled", true)).retrieve().toBodilessEntity();
	}

	@Override
	public void discardUser(String userId) {
		try {
			http.delete().uri("/admin/realms/{realm}/users/{id}", realm, userId)
				.headers(h -> h.setBearerAuth(token())).retrieve().toBodilessEntity();
		} catch (HttpClientErrorException.NotFound ignored) {
			// Deletion can be retried safely after a timeout.
		} catch (RuntimeException e) {
			log.error("Unable to remove incomplete Keycloak registration {}", userId, e);
		}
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
