-- database for GymQueue project
-- run it one time: mysql -u root -p < server/src/main/resources/schema.sql

CREATE DATABASE IF NOT EXISTS gym_queue_db;
USE gym_queue_db;

CREATE TABLE IF NOT EXISTS users (
                                     id            BIGINT AUTO_INCREMENT PRIMARY KEY,
                                     name          VARCHAR(100) NOT NULL,
    email         VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP
    );

CREATE TABLE IF NOT EXISTS workouts (
                                        id           BIGINT AUTO_INCREMENT PRIMARY KEY,
                                        title        VARCHAR(100) NOT NULL,
    coach_name   VARCHAR(100) NOT NULL,
    max_capacity INT NOT NULL,
    scheduled_at DATETIME NOT NULL
    );

-- one user can have only one booking on one workout
CREATE TABLE IF NOT EXISTS bookings (
                                        user_id    BIGINT NOT NULL,
                                        workout_id BIGINT NOT NULL,
                                        status     VARCHAR(20) NOT NULL, -- ENROLLED or WAITING
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, workout_id),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (workout_id) REFERENCES workouts(id) ON DELETE CASCADE
    );

-- some test workouts
INSERT INTO workouts (title, coach_name, max_capacity, scheduled_at) VALUES
                                                                         ('Yoga',     'Anna',   2, '2026-12-10 09:00:00'),
                                                                         ('CrossFit', 'Timur',  3, '2026-12-10 18:00:00'),
                                                                         ('Boxing',   'Rustam', 2, '2026-12-11 19:00:00');