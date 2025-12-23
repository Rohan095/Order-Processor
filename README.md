# Order Processor (Multi-threaded Demo)

A small, interview-ready Java project that demonstrates a multi-threaded order processing pipeline with producers, consumers, retries with exponential backoff, batching, JDBC/Postgres persistence, basic monitoring, graceful shutdown, unit tests, and Docker Compose for easy end-to-end demo.

This repository contains a compact but complete implementation suitable for running locally or inside Docker. It's designed to showcase concurrent design patterns (producer-consumer, delayed retries), JDBC batch writes, connection pooling, and simple metrics exposure.

## Features

- Producer-consumer pipeline using a BlockingQueue
- Multiple producer threads that generate synthetic orders
- Worker threads that process orders and simulate transient failures
- Retry manager using a DelayQueue with exponential backoff (configurable attempts)
- Batch database writer that flushes processed orders to PostgreSQL using JDBC batch inserts
- HikariCP for connection pooling
- Lightweight HTTP metrics endpoint exposing simple counters at `/metrics`
- Graceful shutdown that flushes in-memory buffers and stops executors
- Unit tests (JUnit 5) for key components
- Dockerized with a multi-stage `Dockerfile` and `docker-compose.yml` (Postgres + app)

## Project layout

- `src/main/java` — application source
- `src/main/resources/schema.sql` — database schema
- `src/test/java` — unit tests
- `Dockerfile`, `docker-entrypoint.sh`, `docker-compose.yml` — containerization
- `pom.xml` — Maven build config

## Requirements

- Java 11+ (project targets Java 11 but runs on newer JDKs)
- Maven (for building locally) — if not available, you can use the provided Docker build
- Docker & Docker Compose (for the one-command demo)

## Quick run (recommended): Docker Compose

This starts PostgreSQL and the app, applies the schema, and runs the processor. From the repository root:

```bash
docker compose up --build -d
```

- Wait a few seconds for Postgres to initialize and the app to start.
- Metrics are exposed on port 8085 of the host. Check:

```bash
curl -sS http://localhost:8085/metrics
```

To view logs:

```bash
docker compose logs -f app
```

To stop and remove containers:

```bash
docker compose down
```

## Run locally (without Docker)

1. Ensure you have a running PostgreSQL instance and create a database for the demo. Example (local Postgres):

```sql
CREATE DATABASE order_demo;
```

2. Apply the schema in `src/main/resources/schema.sql` to the database (or let the Docker entrypoint do it for you).

3. Edit `Main.java` or provide environment variables when running to point to your DB. The application reads the JDBC URL from the `JDBC_URL` environment variable. Example JDBC URL for local Postgres:

```
JDBC_URL=jdbc:postgresql://localhost:5432/order_demo?user=postgres&password=postgres
```

4. Build and run with Maven:

```bash
mvn -DskipTests=false package
java -jar target/order-processor-1.0-SNAPSHOT-shaded.jar
```

The app logs will show producers, retries, and periodic batch flushes. The `/metrics` endpoint will be available on port 8085.

## Tests

Run unit tests with Maven:

```bash
mvn test
```

Two lightweight unit tests are included that cover retry scheduling and basic processor behavior. For stronger confidence, consider adding Testcontainers integration tests.

## Troubleshooting

- If `docker compose up` fails because Docker isn't running, start Docker Desktop (macOS) and retry.
- If the app cannot connect to Postgres inside Docker, check the `db` service health and logs:

```bash
docker compose ps
docker compose logs db
```

- If you see JDBC type errors when inserting timestamps, ensure the code uses `java.sql.Timestamp` when binding `java.time.Instant` to a PreparedStatement (the project already applies this fix).

## Next improvements (suggested)

- Add Testcontainers-based integration tests to run Postgres in CI
- Replace the simple metrics server with Micrometer + Prometheus for richer telemetry
- Add a GitHub Actions workflow to run tests and build the artifact on push

## Contact / License

This demo is intended for educational and interview purposes. Use and modify freely.

---

A small GitHub Actions workflow that runs `mvn test` and `mvn package` on push can be added to enable CI for the project.
# Multi-Threaded Order Processing System

This project demonstrates a Java backend that produces and consumes orders concurrently, with DB persistence, retries, batching, and basic monitoring.

Requirements:
- Java 11+
- Maven
- PostgreSQL (or adjust JDBC URL to point to another DB)

Quick start:

1. Create DB and run schema:

   psql -h localhost -U postgres -c "CREATE DATABASE ordersdb;" 
   psql -h localhost -U postgres -d ordersdb -f src/main/resources/schema.sql

2. Build and run:

   mvn package
   java -jar target/order-processor-1.0-SNAPSHOT.jar

3. Metrics:

   HTTP GET http://localhost:8085/metrics

Notes:
- Configure DB connection with env vars JDBC_URL, DB_USER, DB_PASS.
- This is a foundational blueprint: more robust error handling, configuration management, and production hardening recommended.

Docker Compose (Postgres + app)
--------------------------------

You can run PostgreSQL and the app together using Docker Compose. This will build the app image (multi-stage) and start a Postgres container.

1. Build and start:

   docker-compose up --build

2. Check metrics:

   HTTP GET http://localhost:8085/metrics

3. Stop:

   docker-compose down

Notes: the entrypoint will wait for Postgres, apply `src/main/resources/schema.sql` and then start the app.
