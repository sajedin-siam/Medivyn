package com.mediconnect.config;

import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/** Lets frontend/src/mock/server.test.ts run its business-rule tests against this API. Never active outside the "test" profile. */
@RestController
@Profile("test")
class TestResetController {

	private final DemoData demo;

	TestResetController(DemoData demo) {
		this.demo = demo;
	}

	@PostMapping("/test/reset")
	void reset() {
		demo.reset();
	}
}
