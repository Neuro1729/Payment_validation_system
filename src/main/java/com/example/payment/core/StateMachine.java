package com.example.payment.core;

import com.example.payment.model.EventType;
import com.example.payment.model.PaymentState;

import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;

/**
 * Finite state machine for validating payment lifecycle transitions.
 */
public final class StateMachine {
    private final Map<PaymentState, Map<EventType, PaymentState>> transitions = new EnumMap<>(PaymentState.class);

    public StateMachine() {
        add(PaymentState.NONE, EventType.PAYMENT_CREATED, PaymentState.CREATED);

        add(PaymentState.CREATED, EventType.PAYMENT_AUTHORIZED, PaymentState.AUTHORIZED);
        add(PaymentState.CREATED, EventType.PAYMENT_FAILED, PaymentState.FAILED);

        add(PaymentState.AUTHORIZED, EventType.PAYMENT_CAPTURED, PaymentState.CAPTURED);
        add(PaymentState.AUTHORIZED, EventType.PAYMENT_FAILED, PaymentState.FAILED);

        add(PaymentState.CAPTURED, EventType.REFUND_CREATED, PaymentState.REFUND_CREATED);
        add(PaymentState.REFUND_CREATED, EventType.REFUND_COMPLETED, PaymentState.REFUND_COMPLETED);
    }

    public Optional<PaymentState> nextState(PaymentState currentState, EventType eventType) {
        return Optional.ofNullable(transitions.getOrDefault(currentState, Map.of()).get(eventType));
    }

    public boolean isAllowed(PaymentState currentState, EventType eventType) {
        return nextState(currentState, eventType).isPresent();
    }

    /**
     * Returns true if some future prerequisite events could move the payment to a state
     * where the provided event type becomes valid. Used for out-of-order buffering.
     */
    public boolean canEventuallyAccept(PaymentState currentState, EventType eventType) {
        if (isAllowed(currentState, eventType)) {
            return true;
        }

        Set<PaymentState> visited = EnumSet.noneOf(PaymentState.class);
        Queue<PaymentState> queue = new ArrayDeque<>();
        queue.offer(currentState);
        visited.add(currentState);

        while (!queue.isEmpty()) {
            PaymentState state = queue.poll();
            if (isAllowed(state, eventType)) {
                return true;
            }
            for (PaymentState next : transitions.getOrDefault(state, Map.of()).values()) {
                if (visited.add(next)) {
                    queue.offer(next);
                }
            }
        }
        return false;
    }

    public String invalidReason(PaymentState currentState, EventType eventType) {
        return eventType + " is not valid from state " + currentState + ".";
    }

    private void add(PaymentState from, EventType event, PaymentState to) {
        transitions.computeIfAbsent(from, ignored -> new EnumMap<>(EventType.class)).put(event, to);
    }
}
