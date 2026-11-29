package com.mediconnect.notification;

/** One way of reaching a user. New channels (push, SMS, email) are new beans; callers do not change. */
public interface NotificationChannel {

	void send(String userId, String text);
}
