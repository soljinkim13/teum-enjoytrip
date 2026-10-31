-- MySQL 8.0+, utf8mb4. Run once before TEUM_STORAGE=jdbc.
CREATE TABLE IF NOT EXISTS users (
  id CHAR(36) PRIMARY KEY,
  email VARCHAR(254) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  nickname VARCHAR(32) NOT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'active',
  created_at VARCHAR(40) NOT NULL,
  updated_at VARCHAR(40) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS trips (
  id CHAR(36) PRIMARY KEY,
  user_id CHAR(36) NOT NULL,
  created_at VARCHAR(40) NOT NULL,
  updated_at VARCHAR(40) NOT NULL,
  planner_input JSON NOT NULL,
  plan_snapshot JSON NOT NULL,
  schema_version INT NOT NULL DEFAULT 1,
  INDEX idx_trips_owner_created(user_id,created_at),
  CONSTRAINT fk_trips_user FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS trip_stops (
  id CHAR(36) PRIMARY KEY,
  trip_id CHAR(36) NOT NULL,
  day_number INT NOT NULL DEFAULT 1,
  visit_order INT NOT NULL,
  place_external_id VARCHAR(128) NULL,
  place_title VARCHAR(512) NOT NULL,
  latitude DOUBLE NULL,
  longitude DOUBLE NULL,
  INDEX idx_trip_stops_order(trip_id,day_number,visit_order),
  CONSTRAINT fk_trip_stops_trip FOREIGN KEY(trip_id) REFERENCES trips(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
-- Future extension: user_preferences (user_id FK, schema_version, preference JSON).

CREATE TABLE IF NOT EXISTS password_reset_tokens (
  token_hash CHAR(64) PRIMARY KEY,
  user_id CHAR(36) NOT NULL,
  expires_epoch BIGINT NOT NULL,
  INDEX idx_reset_expiration(expires_epoch),
  CONSTRAINT fk_reset_user FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
