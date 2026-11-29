package com.mediconnect.common;

import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import java.util.UUID;

/** String ids, so the demo data can keep the readable ids the frontend's mock uses (p1, d1, ...). */
@MappedSuperclass
public abstract class BaseEntity {

	@Id
	@Column(length = 64)
	protected String id;

	@PrePersist
	void assignId() {
		if (id == null) id = UUID.randomUUID().toString();
	}

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}
}
