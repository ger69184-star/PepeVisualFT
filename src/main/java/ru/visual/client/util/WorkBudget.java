package ru.visual.client.util;

/** Fixed-window work limiter, independent from Minecraft for regression tests. Not a packet queue. */
public final class WorkBudget {
    private long start = Long.MIN_VALUE;
    private int used;

    public int take(long now, int requested, int perWindow, int perRequest) {
        if (start == Long.MIN_VALUE || now < start || now - start >= 50_000_000L) {
            start = now;
            used = 0;
        }
        int allowed = Math.max(0, Math.min(Math.min(requested, perRequest), perWindow - used));
        used += allowed;
        return allowed;
    }

    public void reset() { start = Long.MIN_VALUE; used = 0; }
}
