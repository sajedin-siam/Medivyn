package com.mediconnect.notification;

import java.time.Instant;
import org.springframework.stereotype.Component;

/** The bell in the web app. */
@Component
class InAppChannel implements NotificationChannel {

	private final NotificationRepository repo;

	InAppChannel(NotificationRepository repo) {
		this.repo = repo;
	}

	@Override
	public void send(String userId, String text) {
		repo.save(new Notification(userId, text, Instant.now(), false));
	}
}
