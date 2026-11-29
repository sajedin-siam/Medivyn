package com.mediconnect.billing;

import org.springframework.stereotype.Component;

@Component
class CardPayment implements PaymentMethod {

	@Override
	public PaymentType type() {
		return PaymentType.CARD;
	}

	// shortcut: sandbox that approves at once; the SSLCommerz version returns its checkout URL and marks the bill paid on the gateway's callback
	@Override
	public String pay(Bill bill) {
		bill.markPaid(PaymentType.CARD);
		return null;
	}
}
