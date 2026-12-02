package com.mediconnect.account;

import com.mediconnect.blood.BloodGroup;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public interface AccountDtos {

	record UserDto(String id, String name, String email, Role role) {
		public static UserDto of(User u) {
			return new UserDto(u.getId(), u.getName(), u.getEmail(), u.getRole());
		}
	}

	record DoctorDto(String id, String name, String specialty, String department, String hospital, BigDecimal fee, Doctor.Status status) {
		public static DoctorDto of(Doctor d) {
			return new DoctorDto(d.getId(), d.getName(), d.getSpecialty(), d.getDepartment(), d.getHospital(), d.getFee(), d.getStatus());
		}
	}

	record RegisterRequest(
		@NotBlank(message = "Enter your full name") @Size(min = 3, max = 120, message = "Enter your full name") String name,
		@NotBlank(message = "Enter a valid email address") @Email(message = "Enter a valid email address") String email,
		@NotNull(message = "Use at least 8 characters") @Size(min = 8, max = 128, message = "Use at least 8 characters")
		@Pattern(regexp = ".*\\d.*", message = "Include at least one number") String password,
		@NotNull(message = "Choose patient, donor or doctor") Role role,
		BloodGroup bloodGroup,
		@Size(max = 80) String specialty,
		@Pattern(regexp = "\\+?[0-9]{10,15}", message = "Enter a valid phone number, digits only") String phone) {
	}

	record RegisterResponse(String id, String name, String email, Role role, boolean pending) {
	}
}
