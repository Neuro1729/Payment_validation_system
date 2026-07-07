package com.example.payment.core;

import com.example.payment.model.Event;
import com.example.payment.model.EventType;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OutOfOrderEventTest {
    @Test
    void buffersCaptureUntilCreatedAndAuthorizedArrive() {
        EventProcessor processor = new EventProcessor(Duration.ofHours(48), Duration.ofHours(24), Duration.ofHours(48));
        long now = 1_000_000L;

        List<ProcessingResult> captureFirst = processor.process(
                new Event("evt_capture", "pay_1", EventType.PAYMENT_CAPTURED, 30), now);
        assertEquals(ProcessingStatus.PENDING, captureFirst.get(0).status());

        List<ProcessingResult> created = processor.process(
                new Event("evt_create", "pay_1", EventType.PAYMENT_CREATED, 10), now + 1);
        assertTrue(created.stream().anyMatch(result -> result.status() == ProcessingStatus.ACCEPTED
                && result.event().type() == EventType.PAYMENT_CREATED));

        List<ProcessingResult> authorized = processor.process(
                new Event("evt_auth", "pay_1", EventType.PAYMENT_AUTHORIZED, 20), now + 2);

        assertTrue(authorized.stream().anyMatch(result -> result.status() == ProcessingStatus.ACCEPTED
                && result.event().type() == EventType.PAYMENT_AUTHORIZED));
        assertTrue(authorized.stream().anyMatch(result -> result.status() == ProcessingStatus.ACCEPTED
                && result.event().type() == EventType.PAYMENT_CAPTURED));
    }

    @Test
    void buffersRefundCompletedUntilRefundCreatedArrives() {
        EventProcessor processor = new EventProcessor(Duration.ofHours(48), Duration.ofHours(24), Duration.ofHours(48));
        long now = 1_000_000L;

        processor.process(new Event("evt_create", "pay_1", EventType.PAYMENT_CREATED, 10), now);
        processor.process(new Event("evt_auth", "pay_1", EventType.PAYMENT_AUTHORIZED, 20), now + 1);
        processor.process(new Event("evt_capture", "pay_1", EventType.PAYMENT_CAPTURED, 30), now + 2);

        List<ProcessingResult> completedEarly = processor.process(
                new Event("evt_refund_completed", "pay_1", EventType.REFUND_COMPLETED, 50), now + 3);
        assertEquals(ProcessingStatus.PENDING, completedEarly.get(0).status());

        List<ProcessingResult> refundCreated = processor.process(
                new Event("evt_refund_created", "pay_1", EventType.REFUND_CREATED, 40), now + 4);

        assertTrue(refundCreated.stream().anyMatch(result -> result.status() == ProcessingStatus.ACCEPTED
                && result.event().type() == EventType.REFUND_CREATED));
        assertTrue(refundCreated.stream().anyMatch(result -> result.status() == ProcessingStatus.ACCEPTED
                && result.event().type() == EventType.REFUND_COMPLETED));
    }
}
