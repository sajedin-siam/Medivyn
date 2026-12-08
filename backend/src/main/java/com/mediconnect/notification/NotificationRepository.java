package com.mediconnect.notification;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface NotificationRepository extends JpaRepository<Notification, String> {

	Slice<Notification> findByUserIdOrderByCreatedAtDescIdDesc(String userId, Pageable page);

	long countByUserIdAndReadFalse(String userId);

	@Modifying
	@Query("update Notification n set n.read = true where n.userId = :userId and n.read = false")
	void markAllRead(String userId);
}
