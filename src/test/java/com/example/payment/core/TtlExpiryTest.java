package com.example.payment.core;

import com.example.payment.model.Event;
import com.example.payment.model.EventType;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class TtlExpiryTest {
    @Test
    void expiresBlockedPendingEventsWithoutScanningEverything() {
        EventProcessor processor = new EventProcessor(Duration.ofHours(48), Duration.ofSeconds(1), Duration.ofHours(48));

        processor.process(new Event("evt_capture", "pay_1", EventType.PAYMENT_CAPTURED, 30), 1_000L);
        List<ProcessingResult> expired = processor.expireOldData(3_000L);

        assertTrue(expired.stream().anyMatch(result -> result.status() == ProcessingStatus.EXPIRED
                && result.event().eventId().equals("evt_capture")));
    }

    @Test
    void tracksActiveDeduplicationKeysWithTtl() {
        EventProcessor processor = new EventProcessor(Duration.ofSeconds(1), Duration.ofSeconds(1), Duration.ofHours(48));

        processor.process(new Event("evt_1", "pay_1", EventType.PAYMENT_CREATED, 10), 1_000L);
        assertTrue(processor.activeDeduplicationKeyCount(1_500L) >= 1);
        assertTrue(processor.activeDeduplicationKeyCount(3_000L) == 0);
    }
}
