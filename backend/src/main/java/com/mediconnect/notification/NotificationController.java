package com.mediconnect.notification;

import com.mediconnect.account.CurrentUser;
import com.mediconnect.notification.NotificationService.NotificationPage;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class NotificationController {

	private final NotificationService notifications;
	private final CurrentUser current;

	NotificationController(NotificationService notifications, CurrentUser current) {
		this.notifications = notifications;
		this.current = current;
	}

	@GetMapping("/notifications")
	NotificationPage list(@RequestParam(defaultValue = "0") @Min(0) @Max(Integer.MAX_VALUE / NotificationService.PAGE_SIZE) int page) {
		return notifications.list(current.get().getId(), page);
	}

	@PostMapping("/notifications/read-all")
	void readAll() {
		notifications.readAll(current.get().getId());
	}
}
