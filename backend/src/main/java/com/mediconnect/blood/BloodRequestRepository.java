package com.mediconnect.blood;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface BloodRequestRepository extends JpaRepository<BloodRequest, String> {

	List<BloodRequest> findByHospitalIdOrderByCreatedAtDesc(String hospitalId);

	List<BloodRequest> findByRequesterIdOrderByCreatedAtDesc(String requesterId);

	List<BloodRequest> findByStatus(BloodRequest.Status status);

	long countByHospitalIdAndStatus(String hospitalId, BloodRequest.Status status);

	/** Two donors accepting at once must both be counted. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select r from BloodRequest r where r.id = :id")
	Optional<BloodRequest> lockById(String id);
}
