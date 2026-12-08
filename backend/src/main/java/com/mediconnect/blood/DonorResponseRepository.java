package com.mediconnect.blood;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface DonorResponseRepository extends JpaRepository<DonorResponse, String> {

	@Query("select r.requestId from DonorResponse r where r.id = :id and r.donorId = :donorId")
	Optional<String> findRequestId(String id, String donorId);

	List<DonorResponse> findByDonorIdOrderByCreatedAtDesc(String donorId);

	List<DonorResponse> findByRequestIdAndResponse(String requestId, DonorResponse.Answer response);
}
