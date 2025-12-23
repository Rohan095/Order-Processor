package com.example.retry;

import com.example.order.Order;
import org.junit.jupiter.api.Test;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

import static org.junit.jupiter.api.Assertions.*;

class RetryManagerTest {
    @Test
    void scheduleAndRetry() throws Exception {
        BlockingQueue<Order> q = new ArrayBlockingQueue<>(10);
        RetryManager rm = new RetryManager(q);
        Order o = new Order(10.0);
        rm.scheduleRetry(o);
        // give some time for delay thread to process
        Thread.sleep(700);
        Order polled = q.poll();
        assertNotNull(polled);
        rm.shutdown();
    }
}
