package com.mediconnect.account;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface UserRepository extends JpaRepository<User, String> {

	Optional<User> findByEmailIgnoreCase(String email);

	@Query("select p from Patient p order by p.name")
	List<Patient> findPatients();

	@Query("select a from HospitalAdmin a")
	List<HospitalAdmin> findAdmins();
}
