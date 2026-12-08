package com.mediconnect.account;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.Map;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClientException;

class RestKeycloakAdminTest {

	@Test
	void removesTheNewIdentityWhenRoleSetupFails() throws Exception {
		var deleted = new AtomicBoolean();
		var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/", exchange -> {
			String path = exchange.getRequestURI().getPath();
			int status = 503;
			byte[] body = new byte[0];
			if (path.endsWith("/token")) {
				status = 200;
				body = "{\"access_token\":\"test-token\"}".getBytes(StandardCharsets.UTF_8);
				exchange.getResponseHeaders().set("Content-Type", "application/json");
			} else if (path.endsWith("/users")) {
				status = 201;
				exchange.getResponseHeaders().set("Location", "/admin/realms/mediconnect/users/created-donor");
			} else if (path.endsWith("/users/created-donor") && exchange.getRequestMethod().equals("DELETE")) {
				deleted.set(true);
				status = 204;
			}
			exchange.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
			exchange.getResponseBody().write(body);
			exchange.close();
		});
		server.start();
		try {
			var admin = new RestKeycloakAdmin("http://127.0.0.1:" + server.getAddress().getPort(), "mediconnect", "api", "secret");
			assertThrows(RestClientException.class, () -> admin.createUser("A donor", "donor@example.test", "example123", Role.DONOR));
			assertTrue(deleted.get());
		} finally {
			server.stop(0);
		}
	}
	@Test
	void findsAndDiscardsOnlyTheDisabledIdentityFromAnAmbiguousCreate() throws Exception {
		var stagedUsername = new AtomicReference<String>();
		var disabledAtCreation = new AtomicBoolean();
		var deleted = new AtomicBoolean();
		var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/", exchange -> {
			String path = exchange.getRequestURI().getPath();
			String method = exchange.getRequestMethod();
			String body = "";
			int status = 503;
			if (path.endsWith("/token")) {
				status = 200;
				body = "{\"access_token\":\"test-token\"}";
			} else if (path.endsWith("/users") && method.equals("POST")) {
				var payload = new JsonMapper().readValue(exchange.getRequestBody(), Map.class);
				stagedUsername.set((String) payload.get("username"));
				disabledAtCreation.set(Boolean.FALSE.equals(payload.get("enabled")));
			} else if (path.endsWith("/users") && method.equals("GET")
					&& ("username=" + stagedUsername.get() + "&exact=true").equals(exchange.getRequestURI().getQuery())) {
				status = 200;
				body = "[{\"id\":\"created-user\",\"username\":\"" + stagedUsername.get() + "\",\"enabled\":false}]";
			} else if (path.endsWith("/users/created-user") && method.equals("DELETE")) {
				deleted.set(true);
				status = 204;
			}
			byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().set("Content-Type", "application/json");
			exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
			exchange.getResponseBody().write(bytes);
			exchange.close();
		});
		server.start();
		try {
			var admin = new RestKeycloakAdmin("http://127.0.0.1:" + server.getAddress().getPort(), "mediconnect", "api", "secret");
			assertThrows(RestClientException.class, () -> admin.createUser("A patient", "patient@example.test", "example123", Role.PATIENT));
			assertTrue(disabledAtCreation.get());
			assertTrue(stagedUsername.get().startsWith("mediconnect-registration-"));
			assertTrue(deleted.get());
		} finally {
			server.stop(0);
		}
	}

}
