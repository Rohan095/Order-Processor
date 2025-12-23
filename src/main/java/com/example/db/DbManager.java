package com.example.db;

import com.example.order.Order;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Instant;
import java.sql.Timestamp;
import java.util.List;

public class DbManager implements AutoCloseable {
    private static final Logger logger = LoggerFactory.getLogger(DbManager.class);
    private final HikariDataSource ds;

    public DbManager(String jdbcUrl, String user, String password) {
        HikariConfig cfg = new HikariConfig();
        cfg.setJdbcUrl(jdbcUrl);
        cfg.setUsername(user);
        cfg.setPassword(password);
        cfg.setMaximumPoolSize(10);
        cfg.setPoolName("order-pool");
        this.ds = new HikariDataSource(cfg);
    }

    public void batchInsertProcessed(List<Order> orders) throws SQLException {
        if (orders.isEmpty()) return;
        String sql = "INSERT INTO orders(id, created_at, amount, status, attempts, processed_at) VALUES (?,?,?,?,?,?)";
        try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (Order o : orders) {
                ps.setString(1, o.getId());
                ps.setTimestamp(2, Timestamp.from(o.getCreatedAt()));
                ps.setDouble(3, o.getAmount());
                ps.setString(4, o.getStatus().name());
                ps.setInt(5, o.getAttempts());
                ps.setTimestamp(6, Timestamp.from(Instant.now()));
                ps.addBatch();
            }
            int[] result = ps.executeBatch();
            logger.info("Inserted {} rows", result.length);
        }
    }

    @Override
    public void close() {
        if (ds != null) ds.close();
    }
}
