-- 建议先选择数据库
-- CREATE DATABASE IF NOT EXISTS meeting_room CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
-- USE meeting_room;

CREATE TABLE IF NOT EXISTS `user` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `username` VARCHAR(64) NOT NULL,
  `password` VARCHAR(255) NOT NULL,
  `role` ENUM('ADMIN','USER') NOT NULL DEFAULT 'USER',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `meeting_room` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(100) NOT NULL,
  `capacity` INT NOT NULL,
  `location` VARCHAR(200) NOT NULL,
  `status` ENUM('AVAILABLE','UNAVAILABLE','MAINTENANCE') NOT NULL DEFAULT 'AVAILABLE',
  PRIMARY KEY (`id`),
  KEY `idx_meeting_room_capacity` (`capacity`),
  KEY `idx_meeting_room_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `equipment` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `room_id` BIGINT UNSIGNED NOT NULL,
  `equipment_name` VARCHAR(100) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_equipment_room_id` (`room_id`),
  KEY `idx_equipment_name` (`equipment_name`),
  CONSTRAINT `fk_equipment_room`
    FOREIGN KEY (`room_id`) REFERENCES `meeting_room` (`id`)
    ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `time_slot` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `room_id` BIGINT UNSIGNED NOT NULL,
  `start_time` DATETIME NOT NULL,
  `end_time` DATETIME NOT NULL,
  `status` ENUM('FREE','BOOKED','LOCKED') NOT NULL DEFAULT 'FREE',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_time_slot_room_time` (`room_id`, `start_time`, `end_time`),
  KEY `idx_time_slot_status` (`status`),
  CONSTRAINT `fk_time_slot_room`
    FOREIGN KEY (`room_id`) REFERENCES `meeting_room` (`id`)
    ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `ck_time_slot_time` CHECK (`end_time` > `start_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `reservation` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` BIGINT UNSIGNED NOT NULL,
  `room_id` BIGINT UNSIGNED NOT NULL,
  `time_slot_id` BIGINT UNSIGNED NOT NULL,
  `duration_minutes` INT NOT NULL DEFAULT 30,
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `status` ENUM('PENDING','CONFIRMED','CANCELLED') NOT NULL DEFAULT 'PENDING',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_reservation_time_slot` (`time_slot_id`),
  KEY `idx_reservation_user_id` (`user_id`),
  KEY `idx_reservation_room_id` (`room_id`),
  KEY `idx_reservation_status` (`status`),
  CONSTRAINT `fk_reservation_user`
    FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
    ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_reservation_room`
    FOREIGN KEY (`room_id`) REFERENCES `meeting_room` (`id`)
    ON DELETE RESTRICT ON UPDATE CASCADE,
  CONSTRAINT `fk_reservation_time_slot`
    FOREIGN KEY (`time_slot_id`) REFERENCES `time_slot` (`id`)
    ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
