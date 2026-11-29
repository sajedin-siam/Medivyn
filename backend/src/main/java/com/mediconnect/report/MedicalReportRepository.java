package com.mediconnect.report;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MedicalReportRepository extends JpaRepository<MedicalReport, String> {

	List<MedicalReport> findByPatientIdOrderByUploadedAtDesc(String patientId);
}
