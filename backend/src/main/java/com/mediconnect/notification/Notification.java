package com.mediconnect.notification;

import com.mediconnect.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import java.time.Instant;

@Entity
public class Notification extends BaseEntity {

	@Column(nullable = false)
	private String userId;
	@Column(nullable = false, length = 1000)
	private String text;
	private Instant createdAt;
	@Column(name = "is_read")
	private boolean read;

	protected Notification() {
	}

	public Notification(String userId, String text, Instant createdAt, boolean read) {
		this.userId = userId;
		this.text = text;
		this.createdAt = createdAt;
		this.read = read;
	}

	public void markRead() {
		read = true;
	}

	public String getUserId() {
		return userId;
	}

	public String getText() {
		return text;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public boolean isRead() {
		return read;
	}
}
