-- MotherNest Pregnancy Care Database Schema
-- Compatible with MySQL 8.x / MariaDB

CREATE DATABASE IF NOT EXISTS `pregnancycare`
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_general_ci;

USE `pregnancycare`;

-- --------------------------------------------------------
-- Table structure for `users` (Mothers)
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS `users` (
  `id` int NOT NULL AUTO_INCREMENT,
  `full_name` varchar(100) NOT NULL,
  `age` int NOT NULL,
  `username` varchar(50) NOT NULL,
  `password` varchar(255) NOT NULL,
  `pregnancy_week` int NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_users_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- --------------------------------------------------------
-- Table structure for `admin`
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS `admin` (
  `id` int NOT NULL AUTO_INCREMENT,
  `username` varchar(50) NOT NULL,
  `password` varchar(255) NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_admin_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- --------------------------------------------------------
-- Table structure for `symptoms`
-- --------------------------------------------------------
DROP TABLE IF EXISTS `symptoms`;
CREATE TABLE `symptoms` (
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
-- Table structure for `wellness_guidance`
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
-- Table structure for `reminders`
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS `reminders` (
  `id` int NOT NULL AUTO_INCREMENT,
  `type` varchar(100) NOT NULL,
  `message` text NOT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- --------------------------------------------------------
-- Seed initial data (idempotent)
-- --------------------------------------------------------
INSERT IGNORE INTO `admin` (`username`, `password`) VALUES
('admin', 'admin123');

INSERT IGNORE INTO `users` (`full_name`, `age`, `username`, `password`, `pregnancy_week`) VALUES
('Yamuna', 25, 'yamuna', '12345', 10);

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
WHERE NOT EXISTS (SELECT 1 FROM `reminders` LIMIT 1);
