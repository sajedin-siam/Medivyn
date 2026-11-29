package com.mediconnect.notification;

import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

	public record NotificationDto(String id, String text, Instant createdAt, boolean read) {
	}

	private final List<NotificationChannel> channels;
	private final NotificationRepository repo;

	NotificationService(List<NotificationChannel> channels, NotificationRepository repo) {
		this.channels = channels;
		this.repo = repo;
	}

	public void notify(String userId, String text) {
		channels.forEach(c -> c.send(userId, text));
	}

	@Transactional(readOnly = true)
	public List<NotificationDto> list(String userId) {
		return repo.findByUserIdOrderByCreatedAtDesc(userId).stream()
			.map(n -> new NotificationDto(n.getId(), n.getText(), n.getCreatedAt(), n.isRead())).toList();
	}

	@Transactional
	public void readAll(String userId) {
		repo.findByUserIdOrderByCreatedAtDesc(userId).forEach(Notification::markRead);
	}
}
