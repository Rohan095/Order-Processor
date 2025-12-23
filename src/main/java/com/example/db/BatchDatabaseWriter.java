package com.example.db;

import com.example.order.Order;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class BatchDatabaseWriter {
    private static final Logger logger = LoggerFactory.getLogger(BatchDatabaseWriter.class);
    private final List<Order> buffer = new ArrayList<>();
    private final Object lock = new Object();
    private final DbManager dbManager;

    public BatchDatabaseWriter(DbManager dbManager, ScheduledExecutorService scheduler, long flushIntervalSec) {
        this.dbManager = dbManager;
        scheduler.scheduleAtFixedRate(this::flush, flushIntervalSec, flushIntervalSec, TimeUnit.SECONDS);
    }

    public void add(Order o) {
        synchronized (lock) {
            buffer.add(o);
        }
    }

    public void flush() {
        List<Order> toWrite;
        synchronized (lock) {
            if (buffer.isEmpty()) return;
            toWrite = new ArrayList<>(buffer);
            buffer.clear();
        }
        try {
            dbManager.batchInsertProcessed(toWrite);
        } catch (SQLException e) {
            logger.error("Failed to flush batch to DB: {}", e.getMessage());
            // on failure, re-buffer to try again later
            synchronized (lock) {
                buffer.addAll(toWrite);
            }
        }
    }
}
