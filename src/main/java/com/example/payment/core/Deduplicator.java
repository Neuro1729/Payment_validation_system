package com.example.payment.core;

import com.example.payment.model.Event;

import java.time.Duration;

/**
 * Removes duplicate events by event_id using a bounded TTL store.
 */
public final class Deduplicator {
    private final TtlStore<String, String> seenEventFingerprints;

    public Deduplicator(Duration eventIdTtl) {
        this.seenEventFingerprints = new TtlStore<>(eventIdTtl);
    }

    public DeduplicationDecision checkAndRemember(Event event, long arrivalTimeMillis) {
        String eventId = event.eventId();
        String fingerprint = event.fingerprint();

        return seenEventFingerprints.get(eventId, arrivalTimeMillis)
                .map(existingFingerprint -> {
                    if (existingFingerprint.equals(fingerprint)) {
                        return DeduplicationDecision.duplicate();
                    }
                    return DeduplicationDecision.conflict();
                })
                .orElseGet(() -> {
                    seenEventFingerprints.put(eventId, fingerprint, arrivalTimeMillis);
                    return DeduplicationDecision.process();
                });
    }

    public int activeEventIdCount(long nowMillis) {
        return seenEventFingerprints.size(nowMillis);
    }
}
