package com.mediconnect.report;

import com.mediconnect.report.ReportService.ReportDto;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
class ReportController {

	private final ReportService service;

	ReportController(ReportService service) {
		this.service = service;
	}

	@GetMapping("/reports")
	@PreAuthorize("hasRole('PATIENT')")
	List<ReportDto> mine() {
		return service.mine();
	}

	@PostMapping("/reports")
	@PreAuthorize("hasRole('PATIENT')")
	ReportDto upload(@RequestParam("file") MultipartFile file) {
		return service.upload(file);
	}

	@PostMapping("/reports/{id}/send")
	@PreAuthorize("hasRole('PATIENT')")
	ReportDto send(@PathVariable String id, @RequestBody Map<String, String> body) {
		return service.send(id, body.get("hospitalId"));
	}

	@GetMapping("/hospital/reports")
	@PreAuthorize("hasRole('HOSPITAL_ADMIN')")
	List<ReportDto> received() {
		return service.received();
	}

	@GetMapping("/reports/{id}/file")
	@PreAuthorize("hasAnyRole('PATIENT', 'HOSPITAL_ADMIN')")
	ResponseEntity<byte[]> file(@PathVariable String id) {
		var file = service.file(id);
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
			.contentType(MediaType.parseMediaType(file.type()))
			.header(HttpHeaders.CONTENT_DISPOSITION,
				ContentDisposition.attachment().filename(file.name(), StandardCharsets.UTF_8).build().toString())
			.header("X-Content-Type-Options", "nosniff")
			.body(file.bytes());
	}
}
