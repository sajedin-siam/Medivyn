package com.mediconnect.account;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface DonorRepository extends JpaRepository<Donor, String> {

	List<Donor> findByActiveTrue();

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select d from Donor d where d.id = :id")
	Optional<Donor> lockById(String id);
}
