package com.mediconnect.appointment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public interface AppointmentDtos {

	record AppointmentDto(String id, String patientId, String patientName, String doctorId, String doctorName, String specialty,
			Instant dateTime, Appointment.Type type, String meetingLink, String reason, Appointment.Status status) {
		public static AppointmentDto of(Appointment a) {
			return new AppointmentDto(a.getId(), a.getPatientId(), a.getPatientName(), a.getDoctorId(), a.getDoctorName(), a.getSpecialty(),
				a.getDateTime(), a.getType(), a.getMeetingLink(), a.getReason(), a.getStatus());
		}
	}

	record BookRequest(
		@NotBlank(message = "Choose a doctor") String doctorId,
		@NotNull(message = "Choose a time") Instant dateTime,
		@NotNull(message = "Choose in person or online") Appointment.Type type,
		@NotBlank(message = "Enter the reason for the visit") @Size(max = 1000, message = "Keep the reason under 1000 characters") String reason) {
	}
}
