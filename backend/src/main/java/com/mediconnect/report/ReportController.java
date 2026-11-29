package com.mediconnect.report;

import com.mediconnect.report.ReportService.ReportDto;
import java.util.List;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@PreAuthorize("hasRole('PATIENT')")
class ReportController {

	private final ReportService service;

	ReportController(ReportService service) {
		this.service = service;
	}

	@GetMapping("/reports")
	List<ReportDto> mine() {
		return service.mine();
	}

	@PostMapping("/reports")
	ReportDto upload(@RequestParam("file") MultipartFile file) {
		return service.upload(file);
	}

	@PostMapping("/reports/{id}/send")
	ReportDto send(@PathVariable String id, @RequestBody Map<String, String> body) {
		return service.send(id, body.get("hospitalId"));
	}
}
