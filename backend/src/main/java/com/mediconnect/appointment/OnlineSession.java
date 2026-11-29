package com.mediconnect.appointment;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import java.time.Instant;

@Entity
@DiscriminatorValue("ONLINE")
public class OnlineSession extends Appointment {

	private String meetingLink;

	protected OnlineSession() {
	}

	public OnlineSession(String patientId, String patientName, String doctorId, String doctorName, String specialty, Instant dateTime, String reason, String meetingLink) {
		super(patientId, patientName, doctorId, doctorName, specialty, dateTime, reason);
		this.meetingLink = meetingLink;
	}

	@Override
	public Type getType() {
		return Type.ONLINE;
	}

	@Override
	public String getMeetingLink() {
		return meetingLink;
	}
}
