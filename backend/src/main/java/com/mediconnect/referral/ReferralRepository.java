package com.mediconnect.referral;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReferralRepository extends JpaRepository<Referral, String> {

	List<Referral> findByFromDoctorIdOrderByCreatedAtDesc(String doctorId);

	List<Referral> findByHospitalIdOrderByCreatedAtDesc(String hospitalId);
}
