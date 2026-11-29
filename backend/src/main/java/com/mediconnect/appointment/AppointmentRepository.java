package com.mediconnect.appointment;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppointmentRepository extends JpaRepository<Appointment, String> {

	List<Appointment> findByPatientIdOrderByDateTime(String patientId);

	List<Appointment> findByDoctorIdOrderByDateTime(String doctorId);

	List<Appointment> findByDoctorIdAndStatusNotAndDateTimeBetween(String doctorId, Appointment.Status status, Instant from, Instant to);

	boolean existsByDoctorIdAndDateTimeAndStatusNot(String doctorId, Instant dateTime, Appointment.Status status);

	boolean existsByDoctorIdAndPatientId(String doctorId, String patientId);

	long countByDoctorIdAndStatus(String doctorId, Appointment.Status status);

	List<Appointment> findByStatusNot(Appointment.Status status);
}
