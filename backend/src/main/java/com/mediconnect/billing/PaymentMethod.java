package com.mediconnect.billing;

/** One way to pay a bill. A new method is a new bean; BillingService picks it by type. */
public interface PaymentMethod {

	PaymentType type();

	/** Starts the payment. Returns the gateway page to send the patient to, or null when nothing is left to do online. */
	String pay(Bill bill);
}
