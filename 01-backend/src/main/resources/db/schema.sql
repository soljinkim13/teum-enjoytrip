-- MySQL 8.0.16+ / 8.4. Fresh database: run through 04-scripts/setup-db.py.
-- No DROP/TRUNCATE statements. Existing installations require an explicit migration.
CREATE TABLE IF NOT EXISTS sidos (
  no INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  sido_code INT NOT NULL UNIQUE,
  sido_name VARCHAR(20)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS guguns (
  no INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  sido_code INT NOT NULL,
  gugun_code INT NOT NULL,
  gugun_name VARCHAR(20),
  UNIQUE KEY uk_gugun_region(sido_code,gugun_code),
  CONSTRAINT fk_gugun_sido FOREIGN KEY(sido_code) REFERENCES sidos(sido_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS contenttypes (
  content_type_id INT PRIMARY KEY,
  content_type_name VARCHAR(45)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS attractions (
  no INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  content_id INT UNIQUE,
  title VARCHAR(500),
  content_type_id INT,
  area_code INT,
  si_gun_gu_code INT,
  first_image1 VARCHAR(2048),
  first_image2 VARCHAR(2048),
  map_level INT,
  latitude DECIMAL(20,17),
  longitude DECIMAL(20,17),
  tel VARCHAR(100),
  addr1 VARCHAR(500),
  addr2 VARCHAR(500),
  homepage TEXT,
  overview TEXT,
  INDEX idx_attraction_region_type(area_code,si_gun_gu_code,content_type_id,no),
  INDEX idx_attraction_type(content_type_id),
  INDEX idx_attraction_coordinates(latitude,longitude),
  CONSTRAINT fk_attraction_sido FOREIGN KEY(area_code) REFERENCES sidos(sido_code),
  CONSTRAINT fk_attraction_gugun FOREIGN KEY(area_code,si_gun_gu_code) REFERENCES guguns(sido_code,gugun_code),
  CONSTRAINT fk_attraction_type FOREIGN KEY(content_type_id) REFERENCES contenttypes(content_type_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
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
  attraction_no INT NULL,
  place_external_id VARCHAR(128) NULL,
  place_title VARCHAR(512) NOT NULL,
  latitude DOUBLE NULL,
  longitude DOUBLE NULL,
  INDEX idx_trip_stops_order(trip_id,day_number,visit_order),
  CONSTRAINT fk_trip_stops_trip FOREIGN KEY(trip_id) REFERENCES trips(id) ON DELETE CASCADE
  ,CONSTRAINT fk_stop_attraction FOREIGN KEY(attraction_no) REFERENCES attractions(no) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS user_preferences (
  user_id CHAR(36) PRIMARY KEY,
  survey_version INT NOT NULL DEFAULT 1,
  completed BOOLEAN NOT NULL DEFAULT FALSE,
  preference_mode VARCHAR(16) NOT NULL DEFAULT 'custom',
  pace DOUBLE NOT NULL CHECK(pace BETWEEN 0 AND 1),
  travel_tolerance VARCHAR(10) NOT NULL CHECK(travel_tolerance IN ('low','medium','high')),
  walking_tolerance VARCHAR(10) NOT NULL CHECK(walking_tolerance IN ('low','medium','high')),
  discovery_style DOUBLE NOT NULL CHECK(discovery_style BETWEEN 0 AND 1),
  environment_preference VARCHAR(10) NOT NULL CHECK(environment_preference IN ('indoor','balanced','outdoor')),
  atmosphere_preference VARCHAR(10) NOT NULL CHECK(atmosphere_preference IN ('quiet','balanced','lively')),
  food_importance DOUBLE NOT NULL CHECK(food_importance BETWEEN 0 AND 1),
  cafe_importance DOUBLE NOT NULL CHECK(cafe_importance BETWEEN 0 AND 1),
  rest_importance DOUBLE NOT NULL CHECK(rest_importance BETWEEN 0 AND 1),
  created_at VARCHAR(40) NOT NULL,
  updated_at VARCHAR(40) NOT NULL,
  CONSTRAINT fk_preference_user FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS user_preference_categories (
  user_id CHAR(36) NOT NULL,
  category_code VARCHAR(16) NOT NULL CHECK(category_code IN ('nature','food','cafe','culture','history','shopping','photo','local','activity')),
  weight DOUBLE NOT NULL CHECK(weight BETWEEN 0 AND 1),
  PRIMARY KEY(user_id,category_code),
  CONSTRAINT fk_category_preference FOREIGN KEY(user_id) REFERENCES user_preferences(user_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS password_reset_tokens (
  token_hash CHAR(64) PRIMARY KEY,
  user_id CHAR(36) NOT NULL,
  expires_epoch BIGINT NOT NULL,
  INDEX idx_reset_expiration(expires_epoch),
  CONSTRAINT fk_reset_user FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
