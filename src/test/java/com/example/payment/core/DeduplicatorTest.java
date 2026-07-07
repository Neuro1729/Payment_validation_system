package com.example.payment.core;

import com.example.payment.model.Event;
import com.example.payment.model.EventType;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DeduplicatorTest {
    @Test
    void ignoresExactDuplicateEventIdWithinTtl() {
        EventProcessor processor = new EventProcessor(Duration.ofHours(48), Duration.ofHours(24), Duration.ofHours(48));
        Event event = new Event("evt_1", "pay_1", EventType.PAYMENT_CREATED, 10);

        processor.process(event, 1_000L);
        List<ProcessingResult> second = processor.process(event, 2_000L);

        assertEquals(ProcessingStatus.DUPLICATE, second.get(0).status());
    }

    @Test
    void flagsSameEventIdWithDifferentPayload() {
        EventProcessor processor = new EventProcessor(Duration.ofHours(48), Duration.ofHours(24), Duration.ofHours(48));

        processor.process(new Event("evt_1", "pay_1", EventType.PAYMENT_CREATED, 10), 1_000L);
        List<ProcessingResult> second = processor.process(new Event("evt_1", "pay_1", EventType.PAYMENT_CAPTURED, 10), 2_000L);

        assertEquals(ProcessingStatus.CONFLICTING_DUPLICATE, second.get(0).status());
    }

    @Test
    void allowsSameEventIdAfterDeduplicationTtlExpires() {
        EventProcessor processor = new EventProcessor(Duration.ofSeconds(1), Duration.ofHours(24), Duration.ofHours(48));
        Event event = new Event("evt_1", "pay_1", EventType.PAYMENT_CREATED, 10);

        processor.process(event, 1_000L);
        List<ProcessingResult> second = processor.process(event, 3_000L);

        assertEquals(ProcessingStatus.LOGICAL_DUPLICATE, second.get(0).status());
    }
}
