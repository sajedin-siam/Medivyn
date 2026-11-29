package com.mediconnect.account;

import com.mediconnect.account.AccountDtos.RegisterRequest;
import com.mediconnect.account.AccountDtos.RegisterResponse;
import com.mediconnect.account.AccountDtos.UserDto;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class AccountController {

	private final AccountService accounts;
	private final CurrentUser current;

	AccountController(AccountService accounts, CurrentUser current) {
		this.accounts = accounts;
		this.current = current;
	}

	@GetMapping("/me")
	UserDto me() {
		return UserDto.of(current.get());
	}

	@PostMapping("/accounts/register")
	RegisterResponse register(@Valid @RequestBody RegisterRequest body) {
		return accounts.register(body);
	}
}
