package com.example.payment.core;

import com.example.payment.model.Event;
import com.example.payment.model.EventType;
import com.example.payment.model.PaymentState;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;

/**
 * Mutable per-payment state. Package-private on purpose; EventProcessor owns it.
 */
final class PaymentContext {
    private final String paymentId;
    private PaymentState state = PaymentState.NONE;
    private long expiresAtMillis;

    private final PriorityQueue<Event> pendingQueue = new PriorityQueue<>();
    private final Map<String, Event> pendingByEventId = new HashMap<>();
    private final Map<EventType, Event> appliedEventsByType = new EnumMap<>(EventType.class);

    PaymentContext(String paymentId, long expiresAtMillis) {
        this.paymentId = paymentId;
        this.expiresAtMillis = expiresAtMillis;
    }

    String paymentId() {
        return paymentId;
    }

    PaymentState state() {
        return state;
    }

    void state(PaymentState state) {
        this.state = state;
    }

    long expiresAtMillis() {
        return expiresAtMillis;
    }

    void expiresAtMillis(long expiresAtMillis) {
        this.expiresAtMillis = expiresAtMillis;
    }

    void addPending(Event event) {
        pendingByEventId.put(event.eventId(), event);
        pendingQueue.offer(event);
    }

    boolean hasPending(String eventId) {
        return pendingByEventId.containsKey(eventId);
    }

    Optional<Event> removePending(String eventId) {
        return Optional.ofNullable(pendingByEventId.remove(eventId));
    }

    Event peekPending() {
        removeStaleQueueHeads();
        return pendingQueue.peek();
    }

    Event pollPending() {
        removeStaleQueueHeads();
        Event event = pendingQueue.poll();
        if (event != null) {
            pendingByEventId.remove(event.eventId());
        }
        return event;
    }

    boolean hasApplied(EventType eventType) {
        return appliedEventsByType.containsKey(eventType);
    }

    void markApplied(Event event) {
        appliedEventsByType.put(event.type(), event);
    }

    boolean hasPendingEvents() {
        return !pendingByEventId.isEmpty();
    }

    private void removeStaleQueueHeads() {
        while (!pendingQueue.isEmpty() && !pendingByEventId.containsKey(pendingQueue.peek().eventId())) {
            pendingQueue.poll();
        }
    }
}
