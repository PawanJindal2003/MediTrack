package com.airtribe.meditrack.billing;

/** Strategy for computing tax on a bill subtotal (bonus: Strategy pattern). */
public interface BillingStrategy {

    long calculateTax(long subTotal);
}