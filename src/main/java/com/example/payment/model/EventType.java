package com.example.payment.model;

/**
 * Supported payment lifecycle events.
 */
public enum EventType {
    PAYMENT_CREATED,
    PAYMENT_AUTHORIZED,
    PAYMENT_CAPTURED,
    PAYMENT_FAILED,
    REFUND_CREATED,
    REFUND_COMPLETED
}
