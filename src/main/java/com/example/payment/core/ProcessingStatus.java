package com.example.payment.core;

/**
 * Result categories returned by the event processor.
 */
public enum ProcessingStatus {
    ACCEPTED,
    PENDING,
    DUPLICATE,
    LOGICAL_DUPLICATE,
    CONFLICTING_DUPLICATE,
    INVALID,
    EXPIRED
}
