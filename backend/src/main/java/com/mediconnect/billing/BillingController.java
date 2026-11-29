package com.mediconnect.billing;

import com.mediconnect.account.AccountDtos.UserDto;
import com.mediconnect.billing.BillingService.BillDto;
import com.mediconnect.billing.BillingService.NewBill;
import com.mediconnect.billing.BillingService.PayRequest;
import com.mediconnect.billing.BillingService.PayResult;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class BillingController {

	private final BillingService service;

	BillingController(BillingService service) {
		this.service = service;
	}

	@GetMapping("/bills")
	@PreAuthorize("hasAnyRole('PATIENT', 'HOSPITAL_ADMIN')")
	List<BillDto> list() {
		return service.list();
	}

	@PostMapping("/bills/{id}/pay")
	@PreAuthorize("hasRole('PATIENT')")
	PayResult pay(@PathVariable String id, @Valid @RequestBody PayRequest body) {
		return service.pay(id, body.method());
	}

	@GetMapping("/admin/patients")
	@PreAuthorize("hasRole('HOSPITAL_ADMIN')")
	List<UserDto> patients() {
		return service.patients();
	}

	@PostMapping("/admin/bills")
	@PreAuthorize("hasRole('HOSPITAL_ADMIN')")
	BillDto create(@Valid @RequestBody NewBill body) {
		return service.create(body);
	}

	@PostMapping("/admin/bills/{id}/mark-paid")
	@PreAuthorize("hasRole('HOSPITAL_ADMIN')")
	BillDto markPaid(@PathVariable String id) {
		return service.markPaidCash(id);
	}
}
