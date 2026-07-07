package com.example.payment.core;

/**
 * Internal decision returned by the deduplicator.
 */
record DeduplicationDecision(boolean shouldProcess, ProcessingStatus status, String message) {
    static DeduplicationDecision process() {
        return new DeduplicationDecision(true, ProcessingStatus.ACCEPTED, "New event_id.");
    }

    static DeduplicationDecision duplicate() {
        return new DeduplicationDecision(false, ProcessingStatus.DUPLICATE, "Duplicate event_id retry. Ignoring event.");
    }

    static DeduplicationDecision conflict() {
        return new DeduplicationDecision(false, ProcessingStatus.CONFLICTING_DUPLICATE,
                "Same event_id was reused with a different payload. Possible producer bug.");
    }
}
