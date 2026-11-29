package com.mediconnect.account;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface DoctorRepository extends JpaRepository<Doctor, String> {

	List<Doctor> findByStatusOrderByName(Doctor.Status status);

	List<Doctor> findAllByOrderByName();

	long countByStatus(Doctor.Status status);

	long countByDepartmentAndStatus(String department, Doctor.Status status);

	/** Serialises bookings for one doctor, so two patients cannot take the same slot. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select d from Doctor d where d.id = :id")
	Optional<Doctor> lockById(String id);
}
