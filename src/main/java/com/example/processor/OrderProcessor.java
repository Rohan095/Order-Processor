package com.example.processor;

import com.example.order.Order;
import com.example.retry.RetryManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Random;
import java.util.concurrent.Callable;

public class OrderProcessor implements Callable<Order> {
    private static final Logger logger = LoggerFactory.getLogger(OrderProcessor.class);
    private final Order order;
    private final RetryManager retryManager;
    private final Random random = new Random();

    public OrderProcessor(Order order, RetryManager retryManager) {
        this.order = order;
        this.retryManager = retryManager;
    }

    @Override
    public Order call() throws Exception {
        long start = System.currentTimeMillis();
        try {
            // Simulate validation and processing; random failures
            validate(order);
            process(order);
            order.setStatus(Order.Status.PROCESSED);
            logger.debug("Processed order {} in {}ms", order.getId(), (System.currentTimeMillis() - start));
            return order;
        } catch (Exception e) {
            logger.warn("Processing failed for {}: {}", order.getId(), e.getMessage());
            retryManager.scheduleRetry(order);
            throw e;
        }
    }

    private void validate(Order o) throws Exception {
        if (o.getAmount() <= 0) throw new Exception("Invalid amount");
    }

    private void process(Order o) throws Exception {
        // Some orders randomly fail to simulate transient issues
        if (random.nextDouble() < 0.1) {
            throw new Exception("Transient processing error");
        }
        // Simulate work
        Thread.sleep(50 + random.nextInt(100));
    }
}
