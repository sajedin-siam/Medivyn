package com.mediconnect.account;

import com.mediconnect.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.Entity;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;

/**
 * Every account. The id is the Keycloak user id (the token's "sub"), so no mapping table is needed.
 * Passwords live only in Keycloak.
 */
@Entity
@Table(name = "users")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "role")
public abstract class User extends BaseEntity {

	@Column(nullable = false)
	private String name;

	@Column(nullable = false, unique = true)
	private String email;

	/** Optional, for SMS alerts. Digits with an optional leading +. */
	@Column(length = 20)
	private String phone;

	protected User() {
	}

	protected User(String id, String name, String email) {
		this.id = id;
		this.name = name;
		this.email = email;
	}

	public abstract Role getRole();

	public String getName() {
		return name;
	}

	public String getEmail() {
		return email;
	}

	public String getPhone() {
		return phone;
	}

	public void setPhone(String phone) {
		this.phone = phone == null || phone.isBlank() ? null : phone.trim();
	}
}
