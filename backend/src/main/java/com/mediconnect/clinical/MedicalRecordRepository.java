package com.mediconnect.clinical;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MedicalRecordRepository extends JpaRepository<MedicalRecord, String> {

	List<MedicalRecord> findByPatientIdOrderByDateDesc(String patientId);

	List<MedicalRecord> findByDoctorIdOrderByDateDesc(String doctorId);
}
