package com.shiplico.spring;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Only knows the messages of its own process. */
final class MemoryWebhookStore implements WebhookStore {
    private static final long DAY = Duration.ofDays(1).toNanos();

    private final Map<String, Long> times = new ConcurrentHashMap<>();

    @Override
    public boolean contains(String id) {
        Long time = times.get(id);

        return time != null && System.nanoTime() - time < DAY;
    }

    @Override
    public void add(String id) {
        long now = System.nanoTime();
        times.values().removeIf(time -> now - time >= DAY);
        times.put(id, now);
    }
}
