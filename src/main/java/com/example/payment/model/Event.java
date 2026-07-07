package com.example.payment.model;

import java.util.Objects;

/**
 * Immutable event model.
 *
 * timestamp is event time in epoch milliseconds.
 * The processor accepts a separate arrivalTimeMillis so tests can simulate late arrivals.
 */
public record Event(
        String eventId,
        String paymentId,
        EventType type,
        long timestamp
) implements Comparable<Event> {

    public Event {
        Objects.requireNonNull(eventId, "eventId cannot be null");
        Objects.requireNonNull(paymentId, "paymentId cannot be null");
        Objects.requireNonNull(type, "type cannot be null");
        if (eventId.isBlank()) {
            throw new IllegalArgumentException("eventId cannot be blank");
        }
        if (paymentId.isBlank()) {
            throw new IllegalArgumentException("paymentId cannot be blank");
        }
        if (timestamp < 0) {
            throw new IllegalArgumentException("timestamp cannot be negative");
        }
    }

    /**
     * Fingerprint used to detect conflicting retries with the same event_id but different payload.
     */
    public String fingerprint() {
        return eventId + "|" + paymentId + "|" + type + "|" + timestamp;
    }

    @Override
    public int compareTo(Event other) {
        int byTimestamp = Long.compare(this.timestamp, other.timestamp);
        if (byTimestamp != 0) {
            return byTimestamp;
        }
        return this.eventId.compareTo(other.eventId);
    }
}
