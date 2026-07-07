package com.example.payment.model;

/**
 * Current known state of a payment according to accepted events.
 */
public enum PaymentState {
    NONE,
    CREATED,
    AUTHORIZED,
    CAPTURED,
    FAILED,
    REFUND_CREATED,
    REFUND_COMPLETED
}
