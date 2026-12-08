package com.mediconnect.report;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MedicalReportRepository extends JpaRepository<MedicalReport, String> {

	List<MedicalReport> findByPatientIdOrderByUploadedAtDesc(String patientId);
	@Query("select r from MedicalReport r where :hospitalId member of r.hospitalIds order by r.uploadedAt desc")
	List<MedicalReport> findSharedWith(String hospitalId);
}
