-- ============================================================================
-- OmniVent: Event Reservation and Management System
-- Database setup script for MariaDB / MySQL (XAMPP + phpMyAdmin)
--
-- HOW TO IMPORT: phpMyAdmin -> Import tab (server level) -> choose this file -> Import.
-- Safe to run more than once: it never drops existing data.
-- The default organizer account is NOT created here. The application creates it
-- on first startup (Phase 3) so its password is hashed with BCrypt.
-- ============================================================================

CREATE DATABASE IF NOT EXISTS omnivent_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE omnivent_db;

-- ----------------------------------------------------------------------------
-- Table 1: users  (customers and organizers)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
  user_id        INT           NOT NULL AUTO_INCREMENT,
  full_name      VARCHAR(100)  NOT NULL,
  email          VARCHAR(120)  NOT NULL,
  contact_number VARCHAR(20)   NOT NULL,
  password       VARCHAR(100)  NOT NULL COMMENT 'BCrypt hash, never plain text',
  role           ENUM('CUSTOMER','ORGANIZER') NOT NULL DEFAULT 'CUSTOMER',
  created_at     TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (user_id),
  UNIQUE KEY uq_users_email (email)          -- prevents duplicate registrations
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- Table 2: events
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS events (
  event_id     INT           NOT NULL AUTO_INCREMENT,
  organizer_id INT           NOT NULL,
  event_name   VARCHAR(150)  NOT NULL,
  description  TEXT          NOT NULL,
  category     VARCHAR(60)   NOT NULL,
  location     VARCHAR(200)  NOT NULL,
  image        VARCHAR(255)  NULL COMMENT 'File name inside the uploads folder',
  status       ENUM('PUBLISHED','UNPUBLISHED','ARCHIVED') NOT NULL DEFAULT 'UNPUBLISHED',
  created_at   TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at   TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (event_id),
  KEY idx_events_organizer (organizer_id),
  KEY idx_events_status (status),
  KEY idx_events_category (category),
  CONSTRAINT fk_events_organizer
    FOREIGN KEY (organizer_id) REFERENCES users (user_id)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- Table 3: event_schedules  (one row = one bookable date + time slot)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS event_schedules (
  schedule_id         INT   NOT NULL AUTO_INCREMENT,
  event_id            INT   NOT NULL,
  event_date          DATE  NOT NULL,
  start_time          TIME  NOT NULL,
  end_time            TIME  NOT NULL,
  availability_status ENUM('AVAILABLE','BOOKED') NOT NULL DEFAULT 'AVAILABLE',
  created_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (schedule_id),
  UNIQUE KEY uq_schedule_slot (event_id, event_date, start_time),
  KEY idx_schedule_date (event_date),
  CONSTRAINT chk_schedule_time CHECK (end_time > start_time),
  CONSTRAINT fk_schedule_event
    FOREIGN KEY (event_id) REFERENCES events (event_id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- Table 4: reservations
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS reservations (
  reservation_id     INT  NOT NULL AUTO_INCREMENT,
  customer_id        INT  NOT NULL,
  event_id           INT  NOT NULL,
  schedule_id        INT  NOT NULL,
  reservation_date   DATE NOT NULL COMMENT 'Copied from event_schedules.event_date when booked',
  reservation_status ENUM('PENDING','CONFIRMED','CANCELLED','REJECTED') NOT NULL DEFAULT 'PENDING',
  remarks            VARCHAR(500) NULL,
  created_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

  -- Double-booking guard. This column holds the schedule_id only while the
  -- reservation is active (PENDING or CONFIRMED); otherwise it is NULL.
  -- A UNIQUE index allows many NULLs but only one of each real value, so:
  --   * two active reservations can never share a schedule, and
  --   * CANCELLED / REJECTED rows never block the schedule again.
  active_schedule_id INT GENERATED ALWAYS AS
      (IF(reservation_status IN ('PENDING','CONFIRMED'), schedule_id, NULL)) STORED,

  PRIMARY KEY (reservation_id),
  UNIQUE KEY uq_one_active_per_schedule (active_schedule_id),
  KEY idx_res_customer (customer_id),
  KEY idx_res_event (event_id),
  KEY idx_res_schedule (schedule_id),
  KEY idx_res_status (reservation_status),
  CONSTRAINT fk_res_customer FOREIGN KEY (customer_id) REFERENCES users (user_id),
  CONSTRAINT fk_res_event    FOREIGN KEY (event_id)    REFERENCES events (event_id),
  CONSTRAINT fk_res_schedule FOREIGN KEY (schedule_id) REFERENCES event_schedules (schedule_id)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- To start completely over during development (DELETES ALL DATA), run:
--   DROP DATABASE omnivent_db;
-- and import this file again.
-- ----------------------------------------------------------------------------
