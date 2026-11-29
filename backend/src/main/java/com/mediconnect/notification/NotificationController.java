package com.mediconnect.notification;

import com.mediconnect.account.CurrentUser;
import com.mediconnect.notification.NotificationService.NotificationDto;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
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
	List<NotificationDto> list() {
		return notifications.list(current.get().getId());
	}

	@PostMapping("/notifications/read-all")
	void readAll() {
		notifications.readAll(current.get().getId());
	}
}
