package com.mediconnect.billing;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BillRepository extends JpaRepository<Bill, String> {

	List<Bill> findAllByOrderByCreatedAtDesc();

	List<Bill> findByPatientIdOrderByCreatedAtDesc(String patientId);
}
