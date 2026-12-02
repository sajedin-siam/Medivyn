package com.mediconnect.referral;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HospitalRepository extends JpaRepository<Hospital, String> {

	List<Hospital> findAllByOrderByDistanceKm();

	Optional<Hospital> findFirstByNameIgnoreCase(String name);
}
