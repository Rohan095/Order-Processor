package com.example.retry;

import com.example.order.Order;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.DelayQueue;
import java.util.concurrent.Delayed;
import java.util.concurrent.TimeUnit;

public class RetryManager {
    private static final Logger logger = LoggerFactory.getLogger(RetryManager.class);
    private final DelayQueue<DelayedOrder> delayQueue = new DelayQueue<>();
    private final BlockingQueue<Order> targetQueue;
    private volatile boolean running = true;

    public RetryManager(BlockingQueue<Order> targetQueue) {
        this.targetQueue = targetQueue;
        Thread t = new Thread(this::runLoop, "retry-manager");
        t.setDaemon(true);
        t.start();
    }

    public void scheduleRetry(Order o) {
        o.incrementAttempts();
        long backoff = computeBackoff(o.getAttempts());
        if (o.getAttempts() > 3) {
            o.setStatus(Order.Status.FAILED);
            logger.warn("Order {} failed after {} attempts", o.getId(), o.getAttempts());
            return;
        }
        delayQueue.offer(new DelayedOrder(o, System.currentTimeMillis() + backoff));
        logger.info("Scheduled retry for {} in {}ms (attempt {})", o.getId(), backoff, o.getAttempts());
    }

    private long computeBackoff(int attempt) {
        // exponential backoff base 500ms
        return (long) (500L * Math.pow(2, attempt - 1));
    }

    private void runLoop() {
        while (running) {
            try {
                DelayedOrder d = delayQueue.take();
                Order o = d.getOrder();
                // put back onto target processing queue
                targetQueue.put(o);
                logger.info("Re-queued order {} for processing (attempt {})", o.getId(), o.getAttempts());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    public void shutdown() {
        running = false;
    }

    private static class DelayedOrder implements Delayed {
        private final Order order;
        private final long triggerAt;

        DelayedOrder(Order order, long triggerAt) {
            this.order = order;
            this.triggerAt = triggerAt;
        }

        Order getOrder() { return order; }

        @Override
        public long getDelay(TimeUnit unit) {
            long diff = triggerAt - System.currentTimeMillis();
            return unit.convert(diff, TimeUnit.MILLISECONDS);
        }

        @Override
        public int compareTo(Delayed o) {
            if (o instanceof DelayedOrder) {
                return Long.compare(this.triggerAt, ((DelayedOrder) o).triggerAt);
            }
            return 0;
        }
    }
}
