package com.mediconnect.admin;

import com.mediconnect.account.AccountDtos.DoctorDto;
import com.mediconnect.admin.AdminService.DepartmentDto;
import com.mediconnect.admin.AdminService.Summary;
import com.mediconnect.audit.AuditService;
import com.mediconnect.audit.AuditService.AuditDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin")
@PreAuthorize("hasRole('HOSPITAL_ADMIN') and @currentUser.isHospitalAdmin()")
class AdminController {

	record NewDepartment(@NotBlank(message = "Enter a name") @Size(max = 100, message = "Keep the name under 100 characters") String name) {
	}

	private final AdminService admin;
	private final AuditService audit;

	AdminController(AdminService admin, AuditService audit) {
		this.admin = admin;
		this.audit = audit;
	}

	@GetMapping("/doctors")
	List<DoctorDto> doctors() {
		return admin.doctors();
	}

	@PostMapping("/doctors/{id}/approve")
	DoctorDto approve(@PathVariable String id) {
		return admin.approve(id);
	}

	@DeleteMapping("/doctors/{id}")
	void remove(@PathVariable String id) {
		admin.removeDoctor(id);
	}

	@GetMapping("/departments")
	List<DepartmentDto> departments() {
		return admin.departments();
	}

	@PostMapping("/departments")
	DepartmentDto addDepartment(@Valid @RequestBody NewDepartment body) {
		return admin.addDepartment(body.name());
	}

	@DeleteMapping("/departments/{id}")
	void removeDepartment(@PathVariable String id) {
		admin.removeDepartment(id);
	}

	@GetMapping("/summary")
	Summary summary() {
		return admin.summary();
	}

	@GetMapping("/audit")
	List<AuditDto> audit() {
		return audit.recent();
	}
}
