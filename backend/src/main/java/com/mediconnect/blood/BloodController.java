package com.mediconnect.blood;

import com.mediconnect.blood.BloodService.BloodRequestDto;
import com.mediconnect.blood.BloodService.DonorAlertDto;
import com.mediconnect.blood.BloodService.DonorProfileDto;
import com.mediconnect.blood.BloodService.NewBloodRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class BloodController {

	record ActiveRequest(@NotNull Boolean active) {
	}

	record LocationRequest(@NotNull Double latitude, @NotNull Double longitude) {
	}

	record AnswerRequest(@NotNull(message = "Answer accept or decline") DonorResponse.Answer response) {
	}

	private final BloodService service;

	BloodController(BloodService service) {
		this.service = service;
	}

	@GetMapping("/blood-requests")
	@PreAuthorize("hasAnyRole('PATIENT', 'HOSPITAL_ADMIN')")
	List<BloodRequestDto> list() {
		return service.list();
	}

	@PostMapping("/blood-requests")
	@PreAuthorize("hasAnyRole('PATIENT', 'HOSPITAL_ADMIN')")
	BloodRequestDto create(@Valid @RequestBody NewBloodRequest body) {
		return service.create(body);
	}

	@PostMapping("/blood-requests/{id}/cancel")
	@PreAuthorize("hasAnyRole('PATIENT', 'HOSPITAL_ADMIN')")
	BloodRequestDto cancel(@PathVariable String id) {
		return service.cancel(id);
	}

	record NewDonation(@NotBlank String responseId, @Min(1) @Max(10) int units) {
	}

	@GetMapping("/admin/blood-requests/{id}/donors")
	@PreAuthorize("hasRole('HOSPITAL_ADMIN')")
	List<BloodService.DonationCandidate> candidates(@PathVariable String id) {
		return service.candidates(id);
	}

	@PostMapping("/admin/blood-requests/{id}/confirm-donation")
	@PreAuthorize("hasRole('HOSPITAL_ADMIN')")
	BloodRequestDto confirm(@PathVariable String id, @Valid @RequestBody NewDonation body) {
		return service.confirmDonation(id, body.responseId(), body.units());
	}

	@GetMapping("/donor/profile")
	@PreAuthorize("hasRole('DONOR')")
	DonorProfileDto profile() {
		return service.profile();
	}

	@PatchMapping("/donor/profile")
	@PreAuthorize("hasRole('DONOR')")
	DonorProfileDto setActive(@Valid @RequestBody ActiveRequest body) {
		return service.setActive(body.active());
	}

	@PutMapping("/donor/location")
	@PreAuthorize("hasRole('DONOR')")
	DonorProfileDto setLocation(@Valid @RequestBody LocationRequest body) {
		return service.setLocation(body.latitude(), body.longitude());
	}

	@GetMapping("/donor/alerts")
	@PreAuthorize("hasRole('DONOR')")
	List<DonorAlertDto> alerts() {
		return service.alerts();
	}

	@PostMapping("/donor/alerts/{id}/respond")
	@PreAuthorize("hasRole('DONOR')")
	DonorAlertDto respond(@PathVariable String id, @Valid @RequestBody AnswerRequest body) {
		return service.respond(id, body.response());
	}
}
