package com.mediconnect.blood;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface BloodRequestRepository extends JpaRepository<BloodRequest, String> {

	List<BloodRequest> findByHospitalIdOrderByCreatedAtDesc(String hospitalId);

	List<BloodRequest> findByRequesterIdOrderByCreatedAtDesc(String requesterId);

	@Query("""
		select r.id from BloodRequest r
		where r.status = com.mediconnect.blood.BloodRequest.Status.OPEN
		and r.acceptedDonors = 0 and r.remindersSent < :limit
		and coalesce(r.lastReminderAt, r.createdAt) <= :before
		order by r.id
		""")
	List<String> findDueReminderIds(Instant before, int limit);

	long countByHospitalIdAndStatus(String hospitalId, BloodRequest.Status status);

	/** Two donors accepting at once must both be counted. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select r from BloodRequest r where r.id = :id")
	Optional<BloodRequest> lockById(String id);
}
