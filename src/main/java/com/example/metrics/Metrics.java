package com.example.metrics;

import java.util.concurrent.atomic.AtomicLong;

public class Metrics {
    private final AtomicLong produced = new AtomicLong();
    private final AtomicLong processed = new AtomicLong();
    private final AtomicLong failed = new AtomicLong();
    private final AtomicLong totalLatencyMs = new AtomicLong();

    public void incProduced() { produced.incrementAndGet(); }
    public void incProcessed() { processed.incrementAndGet(); }
    public void incFailed() { failed.incrementAndGet(); }
    public void addLatency(long ms) { totalLatencyMs.addAndGet(ms); }

    public long getProduced() { return produced.get(); }
    public long getProcessed() { return processed.get(); }
    public long getFailed() { return failed.get(); }
    public double getAvgLatency() {
        long p = processed.get();
        return p == 0 ? 0.0 : (double) totalLatencyMs.get() / p;
    }
}
