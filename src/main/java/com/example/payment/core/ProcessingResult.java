package com.example.payment.core;

import com.example.payment.model.Event;
import com.example.payment.model.PaymentState;

/**
 * A single processing decision for one event.
 */
public record ProcessingResult(
        ProcessingStatus status,
        Event event,
        PaymentState resultingState,
        String message
) {
    public static ProcessingResult accepted(Event event, PaymentState state) {
        return new ProcessingResult(
                ProcessingStatus.ACCEPTED,
                event,
                state,
                "Accepted. Payment state is now " + state + "."
        );
    }

    public static ProcessingResult pending(Event event, PaymentState state, String reason) {
        return new ProcessingResult(ProcessingStatus.PENDING, event, state, reason);
    }

    public static ProcessingResult duplicate(Event event, PaymentState state, String reason) {
        return new ProcessingResult(ProcessingStatus.DUPLICATE, event, state, reason);
    }

    public static ProcessingResult logicalDuplicate(Event event, PaymentState state, String reason) {
        return new ProcessingResult(ProcessingStatus.LOGICAL_DUPLICATE, event, state, reason);
    }

    public static ProcessingResult conflictingDuplicate(Event event, PaymentState state, String reason) {
        return new ProcessingResult(ProcessingStatus.CONFLICTING_DUPLICATE, event, state, reason);
    }

    public static ProcessingResult invalid(Event event, PaymentState state, String reason) {
        return new ProcessingResult(ProcessingStatus.INVALID, event, state, reason);
    }

    public static ProcessingResult expired(Event event, PaymentState state, String reason) {
        return new ProcessingResult(ProcessingStatus.EXPIRED, event, state, reason);
    }

    @Override
    public String toString() {
        return "{" +
                "status=" + status +
                ", eventId='" + event.eventId() + '\'' +
                ", paymentId='" + event.paymentId() + '\'' +
                ", type=" + event.type() +
                ", state=" + resultingState +
                ", message='" + message + '\'' +
                '}';
    }
}
