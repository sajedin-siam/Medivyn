package com.mediconnect.billing;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BillRepository extends JpaRepository<Bill, String> {

	List<Bill> findByHospitalIdOrderByCreatedAtDesc(String hospitalId);

	List<Bill> findByPatientIdOrderByCreatedAtDesc(String patientId);
}
