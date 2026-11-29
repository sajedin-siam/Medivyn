package com.mediconnect.account;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DonorRepository extends JpaRepository<Donor, String> {

	List<Donor> findByActiveTrue();
}
