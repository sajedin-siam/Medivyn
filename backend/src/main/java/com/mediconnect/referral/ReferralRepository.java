package com.mediconnect.referral;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface ReferralRepository extends JpaRepository<Referral, String> {

	List<Referral> findByFromDoctorIdOrderByCreatedAtDesc(String doctorId);

	List<Referral> findByHospitalIdOrderByCreatedAtDesc(String hospitalId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select r from Referral r where r.id = :id")
	Optional<Referral> lockById(String id);

	interface StatusCount {
		Referral.Status getStatus();
		long getTotal();
	}

	@Query("select r.status as status, count(r) as total from Referral r where r.hospitalId = :hospitalId group by r.status")
	List<StatusCount> countByHospitalGroupedByStatus(String hospitalId);
}
