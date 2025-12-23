package com.example;

import com.example.db.BatchDatabaseWriter;
import com.example.db.DbManager;
import com.example.metrics.Metrics;
import com.example.metrics.MetricsHttpServer;
import com.example.order.Order;
import com.example.processor.OrderProcessor;
import com.example.producer.OrderProducer;
import com.example.retry.RetryManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

public class Main {
    private static final Logger logger = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) throws Exception {
        // config (could be externalized)
        String jdbc = System.getenv().getOrDefault("JDBC_URL", "jdbc:postgresql://localhost:5432/ordersdb");
        String dbUser = System.getenv().getOrDefault("DB_USER", "postgres");
        String dbPass = System.getenv().getOrDefault("DB_PASS", "postgres");

        int producerCount = 2;
        long producePeriodMs = 200;
        int consumerThreads = 4;
        long batchFlushSec = 5;
        int metricsPort = 8085;

        BlockingQueue<Order> queue = new LinkedBlockingQueue<>(10000);
        ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(4);
        ExecutorService consumers = Executors.newFixedThreadPool(consumerThreads);

        Metrics metrics = new Metrics();
        MetricsHttpServer metricsServer = new MetricsHttpServer(metrics, metricsPort);
        metricsServer.start();

        try (DbManager dbManager = new DbManager(jdbc, dbUser, dbPass)) {
            BatchDatabaseWriter batchWriter = new BatchDatabaseWriter(dbManager, scheduler, batchFlushSec);
            RetryManager retryManager = new RetryManager(queue);

            OrderProducer producer = new OrderProducer(scheduler, queue);
            producer.startProducing(producerCount, producePeriodMs);

            // Consumer loop: poll queue and submit processors
            Runnable consumerLoop = () -> {
                while (!Thread.currentThread().isInterrupted()) {
                    try {
                        Order o = queue.take();
                        metrics.incProduced();
                        Future<Order> f = consumers.submit(new OrderProcessor(o, retryManager));
                        try {
                            Order processed = f.get();
                            metrics.incProcessed();
                            batchWriter.add(processed);
                        } catch (ExecutionException ee) {
                            metrics.incFailed();
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            };

            // start consumer threads
            for (int i = 0; i < consumerThreads; i++) {
                Thread t = new Thread(consumerLoop, "consumer-" + i);
                t.start();
            }

            // add shutdown hook
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                logger.info("Shutdown initiated");
                scheduler.shutdown();
                consumers.shutdown();
                try {
                    if (!consumers.awaitTermination(10, TimeUnit.SECONDS)) consumers.shutdownNow();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                batchWriter.flush();
                retryManager.shutdown();
                metricsServer.stop();
                logger.info("Shutdown complete");
            }));

            logger.info("System started. Metrics at http://localhost:{} /metrics", metricsPort);

            // keep main thread alive
            Thread.currentThread().join();
        }
    }
}
