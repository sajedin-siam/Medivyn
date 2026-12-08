package com.mediconnect.referral;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HospitalRepository extends JpaRepository<Hospital, String> {

	List<Hospital> findAllByOrderByDistanceKm();

	List<Hospital> findByNameIgnoreCase(String name);
}
