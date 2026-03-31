CREATE TABLE IF NOT EXISTS user (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(64) NOT NULL,
  password VARCHAR(255) NOT NULL,
  role VARCHAR(20) NOT NULL DEFAULT 'USER',
  create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_user_username ON user (username);

CREATE TABLE IF NOT EXISTS meeting_room (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100) NOT NULL,
  capacity INT NOT NULL,
  location VARCHAR(200) NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE'
);

CREATE INDEX IF NOT EXISTS idx_meeting_room_capacity ON meeting_room (capacity);
CREATE INDEX IF NOT EXISTS idx_meeting_room_status ON meeting_room (status);

CREATE TABLE IF NOT EXISTS equipment (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  room_id BIGINT NOT NULL,
  equipment_name VARCHAR(100) NOT NULL,
  CONSTRAINT fk_equipment_room FOREIGN KEY (room_id) REFERENCES meeting_room (id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_equipment_room_id ON equipment (room_id);
CREATE INDEX IF NOT EXISTS idx_equipment_name ON equipment (equipment_name);

CREATE TABLE IF NOT EXISTS time_slot (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  room_id BIGINT NOT NULL,
  start_time TIMESTAMP NOT NULL,
  end_time TIMESTAMP NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'FREE',
  CONSTRAINT fk_time_slot_room FOREIGN KEY (room_id) REFERENCES meeting_room (id) ON DELETE CASCADE,
  CONSTRAINT uk_time_slot_room_time UNIQUE (room_id, start_time, end_time)
);

CREATE INDEX IF NOT EXISTS idx_time_slot_status ON time_slot (status);

CREATE TABLE IF NOT EXISTS reservation (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  room_id BIGINT NOT NULL,
  time_slot_id BIGINT NOT NULL,
  duration_minutes INT NOT NULL DEFAULT 30,
  create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
  CONSTRAINT fk_reservation_user FOREIGN KEY (user_id) REFERENCES user (id),
  CONSTRAINT fk_reservation_room FOREIGN KEY (room_id) REFERENCES meeting_room (id),
  CONSTRAINT fk_reservation_time_slot FOREIGN KEY (time_slot_id) REFERENCES time_slot (id)
);

CREATE INDEX IF NOT EXISTS idx_reservation_user_id ON reservation (user_id);
CREATE INDEX IF NOT EXISTS idx_reservation_room_id ON reservation (room_id);
CREATE INDEX IF NOT EXISTS idx_reservation_status ON reservation (status);
CREATE INDEX IF NOT EXISTS idx_reservation_time_slot ON reservation (time_slot_id);
