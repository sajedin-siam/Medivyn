package com.mediconnect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mediconnect.account.Donor;
import com.mediconnect.blood.BloodGroup;
import com.mediconnect.blood.BloodRequest;
import com.mediconnect.common.ApiException;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class BloodRulesTest {

	@Test
	void bloodGroupCompatibility() {
		for (BloodGroup recipient : BloodGroup.values()) assertTrue(BloodGroup.O_NEG.canDonateTo(recipient), "O- gives to " + recipient);
		for (BloodGroup donor : BloodGroup.values()) assertTrue(donor.canDonateTo(BloodGroup.AB_POS), donor + " gives to AB+");
		assertTrue(BloodGroup.A_NEG.canDonateTo(BloodGroup.AB_NEG));
		assertFalse(BloodGroup.O_POS.canDonateTo(BloodGroup.O_NEG));
		assertFalse(BloodGroup.A_POS.canDonateTo(BloodGroup.B_POS));
		assertFalse(BloodGroup.AB_POS.canDonateTo(BloodGroup.A_POS));
		assertFalse(BloodGroup.B_NEG.canDonateTo(BloodGroup.A_NEG));
		assertEquals(BloodGroup.AB_NEG, BloodGroup.of("AB-"));
	}

	@Test
	void donorIsIneligibleDuringTheRecoveryPeriod() {
		Instant now = Instant.now();
		Donor d = new Donor("n", "N", "n@x.test", BloodGroup.O_POS);
		assertTrue(d.canDonate(now));
		d.recordDonation(now, 90);
		assertFalse(d.canDonate(now.plus(Duration.ofDays(89))));
		assertThrows(ApiException.class, () -> d.setActive(true, now.plus(Duration.ofDays(89))));
		d.setActive(true, now.plus(Duration.ofDays(91)));
		assertTrue(d.canDonate(now.plus(Duration.ofDays(91))));
	}

	@Test
	void remindersAreSpacedCappedAndStopOnAcceptance() {
		Instant start = Instant.parse("2026-01-01T10:00:00Z");
		BloodRequest r = new BloodRequest("p", "P", BloodGroup.O_POS, 1, "H", "A", true, start);
		long interval = 300; // 20-minute window, 4 reminders
		assertFalse(r.reminderDue(start.plusSeconds(299), 4, interval));
		for (int i = 1; i <= 4; i++) {
			Instant t = start.plusSeconds(interval * i);
			assertTrue(r.reminderDue(t, 4, interval), "reminder " + i);
			r.reminderSent(t);
		}
		assertFalse(r.reminderDue(start.plusSeconds(interval * 10), 4, interval), "capped at 4");

		BloodRequest accepted = new BloodRequest("p", "P", BloodGroup.O_POS, 1, "H", "A", true, start);
		accepted.donorAccepted();
		assertFalse(accepted.reminderDue(start.plusSeconds(interval), 4, interval), "stops once a donor accepts");
	}
}
