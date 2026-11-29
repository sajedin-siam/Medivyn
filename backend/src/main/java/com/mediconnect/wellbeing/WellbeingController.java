package com.mediconnect.wellbeing;

import com.mediconnect.ai.ChatMessage;
import com.mediconnect.wellbeing.WellbeingService.JournalDto;
import com.mediconnect.wellbeing.WellbeingService.NewEntry;
import com.mediconnect.wellbeing.WellbeingService.SharedEntryDto;
import com.mediconnect.wellbeing.WellbeingService.Sharing;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class WellbeingController {

	/** The frontend sends only the last 20 messages. */
	record ChatRequest(@NotNull @Size(max = 20, message = "Send at most 20 messages") List<@Valid ChatMessage> messages) {
	}

	private final WellbeingService service;

	WellbeingController(WellbeingService service) {
		this.service = service;
	}

	@GetMapping("/journal")
	@PreAuthorize("hasRole('PATIENT')")
	List<JournalDto> mine() {
		return service.mine();
	}

	@PostMapping("/journal")
	@PreAuthorize("hasRole('PATIENT')")
	JournalDto write(@Valid @RequestBody NewEntry body) {
		return service.write(body);
	}

	@PutMapping("/journal/{id}")
	@PreAuthorize("hasRole('PATIENT')")
	JournalDto share(@PathVariable String id, @Valid @RequestBody Sharing body) {
		return service.share(id, body.sharedWith());
	}

	@DeleteMapping("/journal/{id}")
	@PreAuthorize("hasRole('PATIENT')")
	void delete(@PathVariable String id) {
		service.delete(id);
	}

	@GetMapping("/doctor/shared-journal")
	@PreAuthorize("hasRole('DOCTOR')")
	List<SharedEntryDto> shared() {
		return service.sharedWithMe();
	}

	@PostMapping("/chat")
	@PreAuthorize("hasRole('PATIENT')")
	ChatMessage chat(@Valid @RequestBody ChatRequest body) {
		return service.chat(body.messages());
	}
}
