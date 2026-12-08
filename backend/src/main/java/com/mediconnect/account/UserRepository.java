package com.mediconnect.account;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface UserRepository extends JpaRepository<User, String> {

	Optional<User> findByEmailIgnoreCase(String email);

	@Query("""
		select p from Patient p where (:patientId is null or p.id = :patientId)
		and (exists (select b.id from Bill b where b.patientId = p.id and b.hospitalId = :hospitalId)
			or exists (select a.id from Appointment a, Doctor d, Hospital h
				where a.patientId = p.id and a.doctorId = d.id and d.hospital = h.name
				and h.id = :hospitalId and a.status <> com.mediconnect.appointment.Appointment.Status.CANCELLED
				and (select count(other.id) from Hospital other where other.name = h.name) = 1))
		order by p.name
		""")
	List<Patient> findPatientsAtHospital(String hospitalId, String patientId);

	@Query("select a from HospitalAdmin a")
	List<HospitalAdmin> findAdmins();
}
