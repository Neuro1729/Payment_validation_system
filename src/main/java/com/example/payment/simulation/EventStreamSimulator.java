package com.example.payment.simulation;

import com.example.payment.core.EventProcessor;
import com.example.payment.core.ProcessingResult;
import com.example.payment.model.Event;
import com.example.payment.model.EventType;

import java.time.Duration;
import java.util.List;

/**
 * CLI demo for the payment event validation engine.
 */
public final class EventStreamSimulator {
    private EventStreamSimulator() {
    }

    public static void main(String[] args) {
        EventProcessor processor = new EventProcessor(
                Duration.ofHours(48),
                Duration.ofHours(24),
                Duration.ofHours(48)
        );

        long baseArrivalTime = 1_712_345_000_000L;

        List<Arrival> stream = List.of(
                // Out of order: capture arrives before create and authorize.
                new Arrival(new Event("evt_capture_1", "pay_1", EventType.PAYMENT_CAPTURED, 30), baseArrivalTime),
                new Arrival(new Event("evt_create_1", "pay_1", EventType.PAYMENT_CREATED, 10), baseArrivalTime + 1000),
                new Arrival(new Event("evt_auth_1", "pay_1", EventType.PAYMENT_AUTHORIZED, 20), baseArrivalTime + 2000),

                // Duplicate by event_id.
                new Arrival(new Event("evt_auth_1", "pay_1", EventType.PAYMENT_AUTHORIZED, 20), baseArrivalTime + 3000),

                // Logical duplicate: different event_id but same payment event type.
                new Arrival(new Event("evt_capture_1_retry_new_id", "pay_1", EventType.PAYMENT_CAPTURED, 31), baseArrivalTime + 4000),

                // Invalid: payment cannot fail after capture.
                new Arrival(new Event("evt_failed_after_capture", "pay_1", EventType.PAYMENT_FAILED, 40), baseArrivalTime + 5000),

                // Refund flow.
                new Arrival(new Event("evt_refund_completed_early", "pay_1", EventType.REFUND_COMPLETED, 60), baseArrivalTime + 6000),
                new Arrival(new Event("evt_refund_created", "pay_1", EventType.REFUND_CREATED, 50), baseArrivalTime + 7000),

                // Suspicious producer bug: same event_id, different payload.
                new Arrival(new Event("evt_create_conflict", "pay_2", EventType.PAYMENT_CREATED, 10), baseArrivalTime + 8000),
                new Arrival(new Event("evt_create_conflict", "pay_2", EventType.PAYMENT_CAPTURED, 10), baseArrivalTime + 9000)
        );

        for (Arrival arrival : stream) {
            System.out.println("\nINPUT  -> " + arrival.event());
            List<ProcessingResult> results = processor.process(arrival.event(), arrival.arrivalTimeMillis());
            for (ProcessingResult result : results) {
                System.out.println("OUTPUT -> " + result);
            }
        }
    }

    private record Arrival(Event event, long arrivalTimeMillis) {
    }
}
