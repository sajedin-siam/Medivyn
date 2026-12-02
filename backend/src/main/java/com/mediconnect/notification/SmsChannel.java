package com.mediconnect.notification;

import com.mediconnect.account.UserRepository;
import java.time.Duration;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * SMS to users who gave a phone number (app.notify.sms.enabled=true), on a background thread; a failure is logged, not thrown.
 * shortcut: posts JSON {"to", "from", "message"} with a Bearer API key; Bangladeshi gateways each use their own field names,
 * so adapt request() to the one you sign up with. Every notification is texted, which costs money: filter here if needed.
 */
@Component
@ConditionalOnProperty(name = "app.notify.sms.enabled", havingValue = "true")
class SmsChannel implements NotificationChannel {

	private static final Logger log = LoggerFactory.getLogger(SmsChannel.class);

	private final RestClient http;
	private final UserRepository users;
	private final String sender;

	SmsChannel(UserRepository users, @Value("${app.notify.sms.url}") String url, @Value("${app.notify.sms.api-key}") String apiKey,
			@Value("${app.notify.sms.sender}") String sender) {
		if (url.isBlank()) throw new IllegalStateException("app.notify.sms.enabled=true needs SMS_URL");
		var requests = new JdkClientHttpRequestFactory();
		requests.setReadTimeout(Duration.ofSeconds(10));
		this.http = RestClient.builder().baseUrl(url).requestFactory(requests).defaultHeader("Authorization", "Bearer " + apiKey).build();
		this.users = users;
		this.sender = sender;
	}

	@Async
	@Override
	public void send(String userId, String text) {
		users.findById(userId).filter(u -> u.getPhone() != null).ifPresent(u -> {
			try {
				http.post().contentType(MediaType.APPLICATION_JSON).body(request(u.getPhone(), text)).retrieve().toBodilessEntity();
			} catch (RuntimeException e) {
				log.warn("SMS notification to user {} failed: {}", userId, e.getMessage());
			}
		});
	}

	Map<String, String> request(String phone, String text) {
		return Map.of("to", phone, "from", sender, "message", text);
	}
}
