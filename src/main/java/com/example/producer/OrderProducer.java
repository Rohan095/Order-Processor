package com.example.producer;

import com.example.order.Order;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Random;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class OrderProducer {
    private static final Logger logger = LoggerFactory.getLogger(OrderProducer.class);
    private final ScheduledExecutorService scheduler;
    private final BlockingQueue<Order> queue;
    private final Random random = new Random();

    public OrderProducer(ScheduledExecutorService scheduler, BlockingQueue<Order> queue) {
        this.scheduler = scheduler;
        this.queue = queue;
    }

    public void startProducing(int producers, long periodMs) {
        for (int i = 0; i < producers; i++) {
            scheduler.scheduleAtFixedRate(() -> {
                try {
                    double amount = 1 + random.nextDouble() * 1000;
                    Order o = new Order(amount);
                    queue.put(o);
                    logger.debug("Produced order {} amount={}", o.getId(), amount);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }, 0, periodMs, TimeUnit.MILLISECONDS);
        }
    }
}
