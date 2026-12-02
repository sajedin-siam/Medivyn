package com.mediconnect.account;

import com.mediconnect.blood.BloodGroup;
import com.mediconnect.common.ApiException;
import jakarta.persistence.Convert;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import java.time.Duration;
import java.time.Instant;

@Entity
@DiscriminatorValue("DONOR")
public class Donor extends User {

	@Convert(converter = BloodGroup.Converter.class)
	private BloodGroup bloodGroup;
	private boolean active;
	private Instant lastDonation;
	/** Set after a donation; the donor cannot switch back on before it. */
	private Instant eligibleFrom;
	/** Where the donor usually is, shared from their device; used only for matching and never returned by the API. */
	private Double latitude;
	private Double longitude;

	protected Donor() {
	}

	public Donor(String id, String name, String email, BloodGroup bloodGroup) {
		super(id, name, email);
		this.bloodGroup = bloodGroup;
		this.active = true;
	}

	@Override
	public Role getRole() {
		return Role.DONOR;
	}

	public boolean inRecovery(Instant now) {
		return eligibleFrom != null && eligibleFrom.isAfter(now);
	}

	public boolean canDonate(Instant now) {
		return active && !inRecovery(now);
	}

	public void setActive(boolean active, Instant now) {
		if (active && inRecovery(now)) throw ApiException.conflict("You are still in your recovery period");
		this.active = active;
	}

	public void recordDonation(Instant now, int recoveryDays) {
		lastDonation = now;
		eligibleFrom = now.plus(Duration.ofDays(recoveryDays));
		active = false;
	}

	public void setLastDonation(Instant lastDonation) {
		this.lastDonation = lastDonation;
	}

	public void setLocation(double latitude, double longitude) {
		if (latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180) throw ApiException.badRequest("That location is not valid");
		this.latitude = latitude;
		this.longitude = longitude;
	}

	public boolean hasLocation() {
		return latitude != null && longitude != null;
	}

	public Double getLatitude() {
		return latitude;
	}

	public Double getLongitude() {
		return longitude;
	}

	public BloodGroup getBloodGroup() {
		return bloodGroup;
	}

	public boolean isActive() {
		return active;
	}

	public Instant getLastDonation() {
		return lastDonation;
	}

	public Instant getEligibleFrom() {
		return eligibleFrom;
	}
}
