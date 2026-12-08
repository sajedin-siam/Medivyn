package com.mediconnect.notification;

import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class NotificationService {

	private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

	public record NotificationDto(String id, String text, Instant createdAt, boolean read) {
	}

	private final List<NotificationChannel> inAppChannels;
	private final List<NotificationChannel> externalChannels;
	private final NotificationRepository repo;

	NotificationService(List<NotificationChannel> channels, NotificationRepository repo) {
		this.inAppChannels = channels.stream().filter(InAppChannel.class::isInstance).toList();
		this.externalChannels = channels.stream().filter(c -> !(c instanceof InAppChannel)).toList();
		this.repo = repo;
	}

	public void notify(String userId, String text) {
		inAppChannels.forEach(c -> c.send(userId, text));
		if (externalChannels.isEmpty()) return;
		if (!TransactionSynchronizationManager.isSynchronizationActive()) {
			sendExternal(userId, text);
			return;
		}
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCommit() {
				sendExternal(userId, text);
			}
		});
	}

	private void sendExternal(String userId, String text) {
		for (NotificationChannel channel : externalChannels) {
			try {
				channel.send(userId, text);
			} catch (RuntimeException e) {
				log.warn("Unable to dispatch notification for account {} ({})", userId, e.getClass().getSimpleName());
			}
		}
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
