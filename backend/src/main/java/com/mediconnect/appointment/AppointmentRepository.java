package com.mediconnect.appointment;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface AppointmentRepository extends JpaRepository<Appointment, String> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select a from Appointment a where a.id = :id")
	Optional<Appointment> lockById(String id);

	List<Appointment> findByPatientIdOrderByDateTime(String patientId);

	List<Appointment> findByDoctorIdOrderByDateTime(String doctorId);

	List<Appointment> findByDoctorIdAndStatusNotAndDateTimeBetween(String doctorId, Appointment.Status status, Instant from, Instant to);

	boolean existsByDoctorIdAndDateTimeAndStatusNot(String doctorId, Instant dateTime, Appointment.Status status);

	boolean existsByDoctorIdAndPatientId(String doctorId, String patientId);

	boolean existsByDoctorIdAndPatientIdAndStatusNot(String doctorId, String patientId, Appointment.Status status);

	default boolean hasCareRelationship(String doctorId, String patientId) {
		return existsByDoctorIdAndPatientIdAndStatusNot(doctorId, patientId, Appointment.Status.CANCELLED);
	}

	long countByDoctorIdAndStatus(String doctorId, Appointment.Status status);

	long countByStatusNotAndDateTimeGreaterThanEqualAndDateTimeLessThan(Appointment.Status status, Instant from, Instant to);
}
