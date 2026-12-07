-- MotherNest Pregnancy Care Database Schema & Non-Destructive Migration
-- Compatible with MySQL 8.x / MariaDB

CREATE DATABASE IF NOT EXISTS `pregnancycare`
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_general_ci;

USE `pregnancycare`;

-- --------------------------------------------------------
-- 1. Table structure for `users` (Mothers) with RBAC `role`
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS `users` (
  `id` int NOT NULL AUTO_INCREMENT,
  `full_name` varchar(100) NOT NULL,
  `age` int NOT NULL,
  `username` varchar(254) NOT NULL,
  `password` varchar(255) NOT NULL,
  `pregnancy_week` int NOT NULL,
  `role` varchar(20) NOT NULL DEFAULT 'USER',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_users_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- --------------------------------------------------------
-- 2. Table structure for `admin` with RBAC `role`
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS `admin` (
  `id` int NOT NULL AUTO_INCREMENT,
  `username` varchar(50) NOT NULL,
  `password` varchar(255) NOT NULL,
  `role` varchar(20) NOT NULL DEFAULT 'ADMIN',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_admin_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- --------------------------------------------------------
-- 3. Table structure for `symptoms`
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS `symptoms` (
  `id` int NOT NULL AUTO_INCREMENT,
  `username` varchar(50) NOT NULL,
  `nausea` varchar(20) NOT NULL,
  `fatigue` varchar(20) NOT NULL,
  `pain` text,
  `mood` varchar(30) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_symptoms_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- --------------------------------------------------------
-- 4. Table structure for `wellness_guidance`
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS `wellness_guidance` (
  `id` int NOT NULL AUTO_INCREMENT,
  `type` varchar(100) NOT NULL,
  `week_range` varchar(100) NOT NULL,
  `message` text NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- --------------------------------------------------------
-- 5. Table structure for `reminders` (Supports both global admin tips & per-user reminders)
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS `reminders` (
  `id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NULL,
  `type` varchar(100) NOT NULL,
  `title` varchar(150) NULL,
  `description` text NULL,
  `message` text NOT NULL,
  `reminder_date` date NULL,
  `status` varchar(20) NOT NULL DEFAULT 'PENDING',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_reminders_user_date` (`user_id`, `reminder_date`),
  CONSTRAINT `fk_reminders_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- --------------------------------------------------------
-- Non-destructive migration for existing databases (MySQL 8.x & MariaDB safe)
-- Preserves all existing tables and records.
-- --------------------------------------------------------
SET @sql = (SELECT IF(
  COALESCE((SELECT CHARACTER_MAXIMUM_LENGTH FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'username'), 254) < 254
  OR COALESCE((SELECT COLLATION_NAME FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'username'), 'utf8mb4_general_ci') <> 'utf8mb4_general_ci',
  'ALTER TABLE `users` MODIFY COLUMN `username` varchar(254) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL',
  'SELECT 1'
));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(
  (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'role') = 0,
  'ALTER TABLE `users` ADD COLUMN `role` varchar(20) NOT NULL DEFAULT ''USER'' AFTER `pregnancy_week`',
  'SELECT 1'
));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(
  (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'admin' AND COLUMN_NAME = 'role') = 0,
  'ALTER TABLE `admin` ADD COLUMN `role` varchar(20) NOT NULL DEFAULT ''ADMIN'' AFTER `password`',
  'SELECT 1'
));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(
  (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reminders' AND COLUMN_NAME = 'user_id') = 0,
  'ALTER TABLE `reminders` ADD COLUMN `user_id` int NULL AFTER `id`',
  'SELECT 1'
));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(
  (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reminders' AND COLUMN_NAME = 'title') = 0,
  'ALTER TABLE `reminders` ADD COLUMN `title` varchar(150) NULL AFTER `type`',
  'SELECT 1'
));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(
  (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reminders' AND COLUMN_NAME = 'description') = 0,
  'ALTER TABLE `reminders` ADD COLUMN `description` text NULL AFTER `title`',
  'SELECT 1'
));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(
  (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reminders' AND COLUMN_NAME = 'reminder_date') = 0,
  'ALTER TABLE `reminders` ADD COLUMN `reminder_date` date NULL AFTER `message`',
  'SELECT 1'
));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(
  (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reminders' AND COLUMN_NAME = 'status') = 0,
  'ALTER TABLE `reminders` ADD COLUMN `status` varchar(20) NOT NULL DEFAULT ''PENDING'' AFTER `reminder_date`',
  'SELECT 1'
));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(
  (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reminders' AND COLUMN_NAME = 'updated_at') = 0,
  'ALTER TABLE `reminders` ADD COLUMN `updated_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP AFTER `created_at`',
  'SELECT 1'
));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(
  (SELECT COUNT(*) FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reminders' AND INDEX_NAME = 'idx_reminders_user_date') = 0,
  'ALTER TABLE `reminders` ADD INDEX `idx_reminders_user_date` (`user_id`, `reminder_date`)',
  'SELECT 1'
));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql = (SELECT IF(
  (SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reminders' AND CONSTRAINT_NAME = 'fk_reminders_user') = 0,
  'ALTER TABLE `reminders` ADD CONSTRAINT `fk_reminders_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE',
  'SELECT 1'
));
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- --------------------------------------------------------
-- Seed initial wellness & reminder tips (idempotent; no plain-text passwords stored)
-- Note: For a brand-new empty database, set INITIAL_ADMIN_USERNAME and
-- INITIAL_ADMIN_PASSWORD env vars so DBConnection seeds a BCrypt-hashed admin.
-- --------------------------------------------------------
INSERT INTO `wellness_guidance` (`type`, `week_range`, `message`)
SELECT * FROM (
  SELECT 'Nutrition' AS type, '1 - 12 Weeks (First Trimester)' AS week_range, 'Include folate-rich foods like spinach, lentils, and citrus fruits to support early neural development.' AS message
  UNION ALL
  SELECT 'Hydration', 'All Weeks', 'Drink 8 to 10 glasses of water throughout the day to stay hydrated and reduce fatigue.'
  UNION ALL
  SELECT 'Rest & Sleep', '13 - 28 Weeks (Second Trimester)', 'Try sleeping on your left side with a supportive pillow to improve circulation for you and your baby.'
  UNION ALL
  SELECT 'Exercise', '29 - 40 Weeks (Third Trimester)', 'Gentle prenatal walks and pelvic stretches help ease back discomfort and prepare your body for labor.'
  UNION ALL
  SELECT 'Mental Health', 'All Weeks', 'Practice 10 minutes of deep breathing or mindfulness daily, and share your feelings with loved ones or your doctor.'
) AS seed_wellness
WHERE NOT EXISTS (SELECT 1 FROM `wellness_guidance` LIMIT 1);

INSERT INTO `reminders` (`type`, `message`)
SELECT * FROM (
  SELECT 'Water Reminder' AS type, 'Drink a glass of water every 45 minutes to stay well hydrated.' AS message
  UNION ALL
  SELECT 'Doctor Visit', 'Keep track of your scheduled monthly prenatal checkup and bring your symptom notes.'
  UNION ALL
  SELECT 'Medicine Reminder', 'Take your prescribed prenatal vitamins, folic acid, and iron supplements on time.'
) AS seed_reminders
WHERE NOT EXISTS (SELECT 1 FROM `reminders` WHERE `user_id` IS NULL LIMIT 1);
