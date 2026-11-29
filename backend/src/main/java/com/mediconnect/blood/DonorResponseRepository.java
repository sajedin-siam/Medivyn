package com.mediconnect.blood;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DonorResponseRepository extends JpaRepository<DonorResponse, String> {

	List<DonorResponse> findByDonorIdOrderByCreatedAtDesc(String donorId);

	List<DonorResponse> findByRequestIdAndResponse(String requestId, DonorResponse.Answer response);
}
