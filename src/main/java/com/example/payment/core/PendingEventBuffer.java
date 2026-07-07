package com.example.payment.core;

import com.example.payment.model.Event;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;

/**
 * Stores out-of-order events per payment.
 *
 * Main DSA idea:
 * - HashMap payment_id -> PaymentContext for O(1) average lookup.
 * - PriorityQueue inside each PaymentContext to process pending events by event timestamp.
 * - A global min-heap to expire pending events without scanning all payments.
 */
public final class PendingEventBuffer {
    private final Duration pendingTtl;
    private final Map<String, PaymentContext> contexts = new HashMap<>();
    private final PriorityQueue<PendingExpiry> pendingExpiryHeap = new PriorityQueue<>();
    private final PriorityQueue<ContextExpiry> contextExpiryHeap = new PriorityQueue<>();

    public PendingEventBuffer(Duration pendingTtl) {
        if (pendingTtl.isZero() || pendingTtl.isNegative()) {
            throw new IllegalArgumentException("pendingTtl must be positive");
        }
        this.pendingTtl = pendingTtl;
    }

    PaymentContext getOrCreateContext(String paymentId, long nowMillis, Duration contextTtl) {
        PaymentContext context = contexts.computeIfAbsent(paymentId,
                id -> new PaymentContext(id, nowMillis + contextTtl.toMillis()));
        touchContext(context, nowMillis, contextTtl);
        return context;
    }

    Optional<PaymentContext> getContext(String paymentId) {
        return Optional.ofNullable(contexts.get(paymentId));
    }

    void addPending(PaymentContext context, Event event, long nowMillis) {
        context.addPending(event);
        pendingExpiryHeap.offer(new PendingExpiry(nowMillis + pendingTtl.toMillis(), event.paymentId(), event.eventId()));
    }

    void touchContext(PaymentContext context, long nowMillis, Duration contextTtl) {
        long expiresAt = nowMillis + contextTtl.toMillis();
        context.expiresAtMillis(expiresAt);
        contextExpiryHeap.offer(new ContextExpiry(expiresAt, context.paymentId()));
    }

    /**
     * Expires blocked pending events and inactive payment contexts without scanning the whole map.
     */
    java.util.List<ProcessingResult> expireOldData(long nowMillis) {
        java.util.List<ProcessingResult> results = new java.util.ArrayList<>();

        while (!pendingExpiryHeap.isEmpty() && pendingExpiryHeap.peek().expiresAtMillis() <= nowMillis) {
            PendingExpiry expiry = pendingExpiryHeap.poll();
            PaymentContext context = contexts.get(expiry.paymentId());
            if (context == null) {
                continue;
            }
            context.removePending(expiry.eventId()).ifPresent(event -> results.add(
                    ProcessingResult.expired(event, context.state(),
                            "Pending event expired while waiting for prerequisite events.")));
        }

        while (!contextExpiryHeap.isEmpty() && contextExpiryHeap.peek().expiresAtMillis() <= nowMillis) {
            ContextExpiry expiry = contextExpiryHeap.poll();
            PaymentContext context = contexts.get(expiry.paymentId());
            if (context != null && context.expiresAtMillis() == expiry.expiresAtMillis() && !context.hasPendingEvents()) {
                contexts.remove(expiry.paymentId());
            }
        }

        return results;
    }

    public int activePaymentCount() {
        return contexts.size();
    }

    private record PendingExpiry(long expiresAtMillis, String paymentId, String eventId)
            implements Comparable<PendingExpiry> {
        @Override
        public int compareTo(PendingExpiry other) {
            return Long.compare(this.expiresAtMillis, other.expiresAtMillis);
        }
    }

    private record ContextExpiry(long expiresAtMillis, String paymentId)
            implements Comparable<ContextExpiry> {
        @Override
        public int compareTo(ContextExpiry other) {
            return Long.compare(this.expiresAtMillis, other.expiresAtMillis);
        }
    }
}
