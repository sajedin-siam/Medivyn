package com.mediconnect.config;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;

/** Keycloak access tokens on every request; each endpoint states its roles with @PreAuthorize. */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

	@Bean
	SecurityFilterChain api(HttpSecurity http) throws Exception {
		http
			// bearer tokens only, no cookies, so there is nothing for CSRF to ride on
			.csrf(c -> c.disable())
			.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.authorizeHttpRequests(a -> a
				.requestMatchers("/error").permitAll()
				.requestMatchers(HttpMethod.GET, "/health").permitAll()
				// /test/reset only exists in the "test" profile
				.requestMatchers(HttpMethod.POST, "/accounts/register", "/test/reset").permitAll()
				.anyRequest().authenticated())
			.oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(SecurityConfig::toAuthentication)));
		return http.build();
	}

	/** Keycloak puts realm roles in realm_access.roles; Spring wants them as ROLE_ authorities. */
	@SuppressWarnings("unchecked")
	static AbstractAuthenticationToken toAuthentication(Jwt jwt) {
		Map<String, Object> realm = jwt.getClaimAsMap("realm_access");
		Collection<String> roles = realm == null ? List.of() : (Collection<String>) realm.getOrDefault("roles", List.of());
		return new JwtAuthenticationToken(jwt, roles.stream().map(r -> new SimpleGrantedAuthority("ROLE_" + r)).toList(), jwt.getSubject());
	}
}
