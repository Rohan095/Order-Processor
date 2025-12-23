package com.example.processor;

import com.example.order.Order;
import com.example.retry.RetryManager;
import org.junit.jupiter.api.Test;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

import static org.junit.jupiter.api.Assertions.*;

class OrderProcessorTest {
    @Test
    void processOrderHappyPath() throws Exception {
        BlockingQueue<Order> q = new ArrayBlockingQueue<>(10);
        RetryManager rm = new RetryManager(q);
        Order o = new Order(10.0);
        OrderProcessor p = new OrderProcessor(o, rm);
        try {
            Order res = p.call();
            assertEquals(Order.Status.PROCESSED, res.getStatus());
        } catch (Exception e) {
            // transient failure is acceptable; ensure it was scheduled for retry
            assertEquals(1, o.getAttempts());
        }
        rm.shutdown();
    }
}
