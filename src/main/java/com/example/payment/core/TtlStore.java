package com.example.payment.core;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;

/**
 * HashMap + MinHeap based TTL store.
 *
 * HashMap gives O(1) average lookup.
 * PriorityQueue keeps the oldest expiry on top, so expiry does not require scanning the full map.
 */
public final class TtlStore<K, V> {
    private final Duration ttl;
    private final Map<K, ValueWithExpiry<V>> values = new HashMap<>();
    private final PriorityQueue<ExpiryKey<K>> expiryHeap = new PriorityQueue<>();

    public TtlStore(Duration ttl) {
        if (ttl.isZero() || ttl.isNegative()) {
            throw new IllegalArgumentException("ttl must be positive");
        }
        this.ttl = ttl;
    }

    public void put(K key, V value, long nowMillis) {
        long expiresAt = nowMillis + ttl.toMillis();
        values.put(key, new ValueWithExpiry<>(value, expiresAt));
        expiryHeap.offer(new ExpiryKey<>(key, expiresAt));
    }

    public Optional<V> get(K key, long nowMillis) {
        evictExpired(nowMillis);
        ValueWithExpiry<V> entry = values.get(key);
        return entry == null ? Optional.empty() : Optional.of(entry.value());
    }

    public boolean containsKey(K key, long nowMillis) {
        return get(key, nowMillis).isPresent();
    }

    public Optional<V> remove(K key) {
        ValueWithExpiry<V> removed = values.remove(key);
        return removed == null ? Optional.empty() : Optional.of(removed.value());
    }

    public int size(long nowMillis) {
        evictExpired(nowMillis);
        return values.size();
    }

    public void evictExpired(long nowMillis) {
        while (!expiryHeap.isEmpty() && expiryHeap.peek().expiresAt() <= nowMillis) {
            ExpiryKey<K> top = expiryHeap.poll();
            ValueWithExpiry<V> current = values.get(top.key());
            if (current != null && current.expiresAt() == top.expiresAt()) {
                values.remove(top.key());
            }
        }
    }

    private record ValueWithExpiry<V>(V value, long expiresAt) {
    }

    private record ExpiryKey<K>(K key, long expiresAt) implements Comparable<ExpiryKey<K>> {
        @Override
        public int compareTo(ExpiryKey<K> other) {
            return Long.compare(this.expiresAt, other.expiresAt);
        }
    }
}
