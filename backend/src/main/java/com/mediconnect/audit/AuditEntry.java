package com.mediconnect.audit;

import com.mediconnect.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import java.time.Instant;

/** Append-only: there is no setter and no delete path. */
@Entity
public class AuditEntry extends BaseEntity {

	@Column(nullable = false, updatable = false)
	private String actor;
	@Column(nullable = false, updatable = false)
	private String action;
	@Column(updatable = false, length = 500)
	private String target;
	@Column(name = "occurred_at", nullable = false, updatable = false)
	private Instant at;

	protected AuditEntry() {
	}

	public AuditEntry(String actor, String action, String target, Instant at) {
		this.actor = actor;
		this.action = action;
		this.target = target;
		this.at = at;
	}

	public String getActor() {
		return actor;
	}

	public String getAction() {
		return action;
	}

	public String getTarget() {
		return target;
	}

	public Instant getAt() {
		return at;
	}
}
