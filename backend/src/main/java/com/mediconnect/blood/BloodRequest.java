package com.mediconnect.blood;

import com.mediconnect.common.ApiException;
import com.mediconnect.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.Instant;

@Entity
public class BloodRequest extends BaseEntity {

	public enum Status { OPEN, FULFILLED, CANCELLED }

	@Column(nullable = false)
	private String requesterId;
	private String requesterName;
	@Convert(converter = BloodGroup.Converter.class)
	private BloodGroup bloodGroup;
	private int units;
	private String hospital;
	private String hospitalId;
	private String area;
	private boolean urgent;
	@Enumerated(EnumType.STRING)
	private Status status;
	private int notifiedDonors;
	private int acceptedDonors;
	private int receivedUnits;
	private int remindersSent;
	private Instant createdAt;
	private Instant lastReminderAt;

	protected BloodRequest() {
	}

	public BloodRequest(String requesterId, String requesterName, BloodGroup bloodGroup, int units, String hospital, String area, boolean urgent, Instant createdAt) {
		this.requesterId = requesterId;
		this.requesterName = requesterName;
		this.bloodGroup = bloodGroup;
		this.units = units;
		this.hospital = hospital;
		this.area = area;
		this.urgent = urgent;
		this.status = Status.OPEN;
		this.createdAt = createdAt;
	}

	public boolean isOpen() {
		return status == Status.OPEN;
	}

	public void cancel() {
		if (!isOpen()) throw ApiException.conflict("This request is no longer open");
		status = Status.CANCELLED;
	}

	void receive(int unitsReceived) {
		if (!isOpen()) throw ApiException.conflict("This request is no longer open");
		if (unitsReceived < 1 || unitsReceived > units - receivedUnits)
			throw ApiException.badRequest("Enter the number of units received, up to the number still needed");
		receivedUnits += unitsReceived;
		if (receivedUnits == units) status = Status.FULFILLED;
	}

	int getReceivedUnits() {
		return receivedUnits;
	}

	public void donorAccepted() {
		acceptedDonors++;
	}

	/** Reminders go out while nobody has accepted, spaced evenly over the window, at most maxCount times. */
	public boolean reminderDue(Instant now, int maxCount, long intervalSeconds) {
		Instant last = lastReminderAt != null ? lastReminderAt : createdAt;
		return isOpen() && acceptedDonors == 0 && remindersSent < maxCount && !last.plusSeconds(intervalSeconds).isAfter(now);
	}

	public void reminderSent(Instant now) {
		remindersSent++;
		lastReminderAt = now;
	}

	public void setCounts(int notified, int accepted, int reminders) {
		this.notifiedDonors = notified;
		this.acceptedDonors = accepted;
		this.remindersSent = reminders;
	}

	public String getRequesterId() {
		return requesterId;
	}

	public String getRequesterName() {
		return requesterName;
	}

	public BloodGroup getBloodGroup() {
		return bloodGroup;
	}

	public int getUnits() {
		return units;
	}

	public BloodRequest atHospital(String hospitalId) {
		this.hospitalId = hospitalId;
		return this;
	}

	public String getHospitalId() {
		return hospitalId;
	}

	public String getHospital() {
		return hospital;
	}

	public String getArea() {
		return area;
	}

	public boolean isUrgent() {
		return urgent;
	}

	public Status getStatus() {
		return status;
	}

	public int getNotifiedDonors() {
		return notifiedDonors;
	}

	public int getAcceptedDonors() {
		return acceptedDonors;
	}

	public int getRemindersSent() {
		return remindersSent;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
