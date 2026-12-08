package com.mediconnect.referral;

import com.mediconnect.referral.ReferralService.Answer;
import com.mediconnect.referral.ReferralService.HospitalDto;
import com.mediconnect.referral.ReferralService.HospitalSettings;
import com.mediconnect.referral.ReferralService.NewReferral;
import com.mediconnect.referral.ReferralService.ReferralDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ReferralController {

	private final ReferralService service;

	ReferralController(ReferralService service) {
		this.service = service;
	}

	@GetMapping("/hospitals")
	List<HospitalDto> hospitals(@RequestParam(required = false) String service) {
		return this.service.hospitals(service);
	}

	@GetMapping("/referrals")
	@PreAuthorize("hasAnyRole('DOCTOR', 'HOSPITAL_ADMIN')")
	List<ReferralDto> list() {
		return service.list();
	}

	@PostMapping("/referrals")
	@PreAuthorize("hasRole('DOCTOR')")
	ReferralDto create(@Valid @RequestBody NewReferral body) {
		return service.create(body);
	}

	@PostMapping("/referrals/{id}/respond")
	@PreAuthorize("hasRole('HOSPITAL_ADMIN')")
	ReferralDto respond(@PathVariable String id, @Valid @RequestBody Answer body) {
		return service.respond(id, body);
	}

	record FollowUp(@NotBlank @Size(max = 1000) String note) {
	}

	@PostMapping("/referrals/{id}/follow-up")
	@PreAuthorize("hasRole('DOCTOR')")
	ReferralDto followUp(@PathVariable String id, @Valid @RequestBody FollowUp body) {
		return service.followUp(id, body.note());
	}

	@GetMapping("/referrals/{id}/alternatives")
	@PreAuthorize("hasRole('DOCTOR')")
	List<HospitalDto> alternatives(@PathVariable String id) {
		return service.alternatives(id);
	}

	@GetMapping("/admin/hospital")
	@PreAuthorize("hasRole('HOSPITAL_ADMIN')")
	HospitalDto myHospital() {
		return service.myHospital();
	}

	@PutMapping("/admin/hospital")
	@PreAuthorize("hasRole('HOSPITAL_ADMIN')")
	HospitalDto update(@Valid @RequestBody HospitalSettings body) {
		return service.updateMyHospital(body);
	}
}
