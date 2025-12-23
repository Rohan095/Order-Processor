CREATE TABLE IF NOT EXISTS orders (
  id TEXT PRIMARY KEY,
  created_at TIMESTAMP,
  amount DOUBLE PRECISION,
  status TEXT,
  attempts INT,
  processed_at TIMESTAMP
);
