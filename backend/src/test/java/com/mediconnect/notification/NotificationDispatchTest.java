package com.mediconnect.notification;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionSynchronizationUtils;

class NotificationDispatchTest {

	@Test
	void externalChannelsOnlySendAfterCommit() {
		var repository = mock(NotificationRepository.class);
		var external = mock(NotificationChannel.class);
		var service = new NotificationService(List.of(new InAppChannel(repository), external), repository);

		TransactionSynchronizationManager.initSynchronization();
		try {
			service.notify("p1", "Cancelled transaction");
			verifyNoInteractions(external);
			TransactionSynchronizationUtils.triggerAfterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
			verifyNoInteractions(external);
		} finally {
			TransactionSynchronizationManager.clearSynchronization();
		}

		TransactionSynchronizationManager.initSynchronization();
		try {
			service.notify("p1", "Committed transaction");
			verifyNoInteractions(external);
			TransactionSynchronizationUtils.triggerAfterCommit();
			verify(external).send("p1", "Committed transaction");
		} finally {
			TransactionSynchronizationManager.clearSynchronization();
		}
	}
}
