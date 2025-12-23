package com.example.metrics;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;

public class MetricsHttpServer {
    private final HttpServer server;

    public MetricsHttpServer(Metrics metrics, int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/metrics", new MetricsHandler(metrics));
        server.setExecutor(null);
    }

    public void start() { server.start(); }
    public void stop() { server.stop(0); }

    private static class MetricsHandler implements HttpHandler {
        private final Metrics metrics;
        MetricsHandler(Metrics metrics) { this.metrics = metrics; }
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String body = String.format("produced=%d\nprocessed=%d\nfailed=%d\navg_latency_ms=%.2f\n",
                    metrics.getProduced(), metrics.getProcessed(), metrics.getFailed(), metrics.getAvgLatency());
            exchange.sendResponseHeaders(200, body.getBytes().length);
            try (OutputStream os = exchange.getResponseBody()) { os.write(body.getBytes()); }
        }
    }
}
