package com.mediconnect.appointment;

import com.mediconnect.account.AccountDtos.DoctorDto;
import com.mediconnect.appointment.AppointmentDtos.AppointmentDto;
import com.mediconnect.appointment.AppointmentDtos.BookRequest;
import jakarta.validation.Valid;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class AppointmentController {

	private final AppointmentService service;

	AppointmentController(AppointmentService service) {
		this.service = service;
	}

	@GetMapping("/doctors")
	List<DoctorDto> doctors(@RequestParam(required = false) String q) {
		return service.searchDoctors(q);
	}

	@GetMapping("/doctors/{id}/slots")
	List<Instant> slots(@PathVariable String id, @RequestParam LocalDate date) {
		return service.freeSlots(id, date);
	}

	@GetMapping("/my-doctors")
	@PreAuthorize("hasRole('PATIENT')")
	List<DoctorDto> myDoctors() {
		return service.myDoctors();
	}

	@GetMapping("/appointments")
	List<AppointmentDto> list() {
		return service.list();
	}

	@PostMapping("/appointments")
	@PreAuthorize("hasRole('PATIENT')")
	AppointmentDto book(@Valid @RequestBody BookRequest body) {
		return service.book(body);
	}

	@PostMapping("/appointments/{id}/cancel")
	@PreAuthorize("hasRole('PATIENT')")
	AppointmentDto cancel(@PathVariable String id) {
		return service.cancel(id);
	}
}
