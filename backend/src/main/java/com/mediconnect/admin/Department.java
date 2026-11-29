package com.mediconnect.admin;

import com.mediconnect.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;

@Entity
public class Department extends BaseEntity {

	@Column(nullable = false, unique = true)
	private String name;

	protected Department() {
	}

	public Department(String id, String name) {
		this.id = id;
		this.name = name;
	}

	public String getName() {
		return name;
	}
}
