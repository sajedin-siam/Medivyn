package com.mediconnect.billing;

import org.springframework.stereotype.Component;

/** Paid at the counter: the bill stays unpaid until staff mark it paid. */
@Component
class CashPayment implements PaymentMethod {

	@Override
	public PaymentType type() {
		return PaymentType.CASH;
	}

	@Override
	public String pay(Bill bill) {
		return null;
	}
}
