package com.example.order;

import java.time.Instant;
import java.util.UUID;

public class Order {
    public enum Status { NEW, PROCESSED, FAILED }

    private final String id;
    private final Instant createdAt;
    private final double amount;
    private Status status;
    private int attempts;

    public Order(double amount) {
        this.id = UUID.randomUUID().toString();
        this.createdAt = Instant.now();
        this.amount = amount;
        this.status = Status.NEW;
        this.attempts = 0;
    }

    public String getId() { return id; }
    public Instant getCreatedAt() { return createdAt; }
    public double getAmount() { return amount; }
    public synchronized Status getStatus() { return status; }
    public synchronized void setStatus(Status s) { this.status = s; }
    public synchronized int getAttempts() { return attempts; }
    public synchronized void incrementAttempts() { this.attempts++; }
}
