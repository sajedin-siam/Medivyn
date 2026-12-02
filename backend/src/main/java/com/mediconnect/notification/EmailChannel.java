package com.mediconnect.notification;

import com.mediconnect.account.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Email to the user's account address (app.notify.email.enabled=true).
 * Sent on a background thread so a slow mail server never holds up the request; a failure is logged, not thrown.
 * shortcut: a message is lost if sending fails or the app stops first; use a transactional outbox when delivery must be guaranteed.
 */
@Component
@ConditionalOnProperty(name = "app.notify.email.enabled", havingValue = "true")
class EmailChannel implements NotificationChannel {

	private static final Logger log = LoggerFactory.getLogger(EmailChannel.class);

	private final JavaMailSender mail;
	private final UserRepository users;
	private final String from;

	EmailChannel(JavaMailSender mail, UserRepository users, @Value("${app.notify.email.from}") String from) {
		this.mail = mail;
		this.users = users;
		this.from = from;
	}

	@Async
	@Override
	public void send(String userId, String text) {
		users.findById(userId).ifPresent(u -> {
			try {
				var msg = new SimpleMailMessage();
				msg.setFrom(from);
				msg.setTo(u.getEmail());
				msg.setSubject("MediConnect: " + (text.length() > 60 ? text.substring(0, 57) + "..." : text));
				msg.setText(text + "\n\nOpen MediConnect to see the details.");
				mail.send(msg);
			} catch (RuntimeException e) {
				log.warn("Email notification to user {} failed: {}", userId, e.getMessage());
			}
		});
	}
}
