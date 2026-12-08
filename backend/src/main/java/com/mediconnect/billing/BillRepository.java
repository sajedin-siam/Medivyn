package com.mediconnect.billing;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface BillRepository extends JpaRepository<Bill, String> {

	List<Bill> findByHospitalIdOrderByCreatedAtDesc(String hospitalId);

	List<Bill> findByPatientIdOrderByCreatedAtDesc(String patientId);

	@Query("select coalesce(sum(b.amount), 0) from Bill b where b.hospitalId = :hospitalId and b.status = :status")
	BigDecimal totalAtHospital(String hospitalId, Bill.Status status);
}
