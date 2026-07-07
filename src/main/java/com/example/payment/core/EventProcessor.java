package com.example.payment.core;

import com.example.payment.model.Event;
import com.example.payment.model.PaymentState;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Main DSA engine.
 *
 * Responsibilities:
 * 1. Deduplicate by event_id.
 * 2. Buffer out-of-order events per payment.
 * 3. Expire old data with heaps.
 * 4. Validate payment transitions using a finite state machine.
 */
public final class EventProcessor {
    private final Deduplicator deduplicator;
    private final StateMachine stateMachine;
    private final PendingEventBuffer pendingBuffer;
    private final Duration paymentContextTtl;

    public EventProcessor(Duration eventIdTtl, Duration pendingEventTtl, Duration paymentContextTtl) {
        this.deduplicator = new Deduplicator(eventIdTtl);
        this.stateMachine = new StateMachine();
        this.pendingBuffer = new PendingEventBuffer(pendingEventTtl);
        if (paymentContextTtl.isZero() || paymentContextTtl.isNegative()) {
            throw new IllegalArgumentException("paymentContextTtl must be positive");
        }
        this.paymentContextTtl = paymentContextTtl;
    }

    /**
     * Process one event. May return multiple results because a new event can unblock older pending events.
     */
    public List<ProcessingResult> process(Event event, long arrivalTimeMillis) {
        List<ProcessingResult> results = new ArrayList<>();

        results.addAll(expireOldData(arrivalTimeMillis));

        DeduplicationDecision deduplicationDecision = deduplicator.checkAndRemember(event, arrivalTimeMillis);
        if (!deduplicationDecision.shouldProcess()) {
            PaymentState state = pendingBuffer.getContext(event.paymentId())
                    .map(PaymentContext::state)
                    .orElse(PaymentState.NONE);
            if (deduplicationDecision.status() == ProcessingStatus.CONFLICTING_DUPLICATE) {
                results.add(ProcessingResult.conflictingDuplicate(event, state, deduplicationDecision.message()));
            } else {
                results.add(ProcessingResult.duplicate(event, state, deduplicationDecision.message()));
            }
            return results;
        }

        PaymentContext context = pendingBuffer.getOrCreateContext(event.paymentId(), arrivalTimeMillis, paymentContextTtl);

        if (context.hasApplied(event.type())) {
            results.add(ProcessingResult.logicalDuplicate(event, context.state(),
                    "Same payment already accepted an event of type " + event.type() + "."));
            return results;
        }

        pendingBuffer.addPending(context, event, arrivalTimeMillis);
        results.addAll(drainProcessableEvents(context, arrivalTimeMillis));

        if (context.hasPending(event.eventId()) && results.stream().noneMatch(result -> result.event().eventId().equals(event.eventId()))) {
            results.add(ProcessingResult.pending(event, context.state(),
                    "Stored in pending buffer because prerequisite events are missing or delayed."));
        }

        return results;
    }

    public List<ProcessingResult> expireOldData(long nowMillis) {
        return pendingBuffer.expireOldData(nowMillis);
    }

    public int activePaymentCount() {
        return pendingBuffer.activePaymentCount();
    }

    public int activeDeduplicationKeyCount(long nowMillis) {
        return deduplicator.activeEventIdCount(nowMillis);
    }

    private List<ProcessingResult> drainProcessableEvents(PaymentContext context, long nowMillis) {
        List<ProcessingResult> results = new ArrayList<>();

        while (true) {
            Event nextEvent = context.peekPending();
            if (nextEvent == null) {
                break;
            }

            if (context.hasApplied(nextEvent.type())) {
                context.pollPending();
                results.add(ProcessingResult.logicalDuplicate(nextEvent, context.state(),
                        "Same payment already accepted an event of type " + nextEvent.type() + "."));
                continue;
            }

            Optional<PaymentState> nextState = stateMachine.nextState(context.state(), nextEvent.type());
            if (nextState.isPresent()) {
                context.pollPending();
                context.state(nextState.get());
                context.markApplied(nextEvent);
                pendingBuffer.touchContext(context, nowMillis, paymentContextTtl);
                results.add(ProcessingResult.accepted(nextEvent, context.state()));
                continue;
            }

            if (stateMachine.canEventuallyAccept(context.state(), nextEvent.type())) {
                break;
            }

            context.pollPending();
            results.add(ProcessingResult.invalid(nextEvent, context.state(),
                    stateMachine.invalidReason(context.state(), nextEvent.type())));
        }

        return results;
    }
}
