package com.example.payment.core;

import com.example.payment.model.Event;
import com.example.payment.model.EventType;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StateMachineTest {
    @Test
    void acceptsValidPaymentLifecycle() {
        EventProcessor processor = new EventProcessor(Duration.ofHours(48), Duration.ofHours(24), Duration.ofHours(48));
        long now = 1_000_000L;

        List<ProcessingResult> created = processor.process(new Event("evt_1", "pay_1", EventType.PAYMENT_CREATED, 10), now);
        List<ProcessingResult> authorized = processor.process(new Event("evt_2", "pay_1", EventType.PAYMENT_AUTHORIZED, 20), now + 1);
        List<ProcessingResult> captured = processor.process(new Event("evt_3", "pay_1", EventType.PAYMENT_CAPTURED, 30), now + 2);

        assertEquals(ProcessingStatus.ACCEPTED, created.get(0).status());
        assertEquals(ProcessingStatus.ACCEPTED, authorized.get(0).status());
        assertEquals(ProcessingStatus.ACCEPTED, captured.get(0).status());
    }

    @Test
    void rejectsFailureAfterCapture() {
        EventProcessor processor = new EventProcessor(Duration.ofHours(48), Duration.ofHours(24), Duration.ofHours(48));
        long now = 1_000_000L;

        processor.process(new Event("evt_1", "pay_1", EventType.PAYMENT_CREATED, 10), now);
        processor.process(new Event("evt_2", "pay_1", EventType.PAYMENT_AUTHORIZED, 20), now + 1);
        processor.process(new Event("evt_3", "pay_1", EventType.PAYMENT_CAPTURED, 30), now + 2);

        List<ProcessingResult> failed = processor.process(new Event("evt_4", "pay_1", EventType.PAYMENT_FAILED, 40), now + 3);

        assertTrue(failed.stream().anyMatch(result -> result.status() == ProcessingStatus.INVALID));
    }
}
