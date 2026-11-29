package com.mediconnect.clinical;

import com.mediconnect.clinical.ClinicalService.RecordDto;
import com.mediconnect.clinical.ClinicalService.RecordRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ClinicalController {

	private final ClinicalService service;

	ClinicalController(ClinicalService service) {
		this.service = service;
	}

	@GetMapping("/records")
	@PreAuthorize("hasAnyRole('PATIENT', 'DOCTOR')")
	List<RecordDto> mine() {
		return service.mine();
	}

	@GetMapping("/patients/{id}/records")
	@PreAuthorize("hasRole('DOCTOR')")
	List<RecordDto> patientHistory(@PathVariable String id) {
		return service.patientHistory(id);
	}

	@PostMapping("/appointments/{id}/record")
	@PreAuthorize("hasRole('DOCTOR')")
	RecordDto record(@PathVariable String id, @Valid @RequestBody RecordRequest body) {
		return service.record(id, body);
	}
}
