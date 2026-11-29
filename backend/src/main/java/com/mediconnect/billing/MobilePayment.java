package com.mediconnect.billing;

import org.springframework.stereotype.Component;

/** bKash. */
@Component
class MobilePayment implements PaymentMethod {

	@Override
	public PaymentType type() {
		return PaymentType.MOBILE;
	}

	// shortcut: sandbox that approves at once; the bKash version returns its checkout URL and marks the bill paid on the gateway's callback
	@Override
	public String pay(Bill bill) {
		bill.markPaid(PaymentType.MOBILE);
		return null;
	}
}
