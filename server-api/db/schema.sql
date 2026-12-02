-- Guest Welcome TV — database schema
--
-- Lives in the dining system's existing database. Every table is prefixed tv_
-- so it never mixes with dining data, and the TV API connects with its own DB
-- user that is granted rights on these tables only:
--
--   CREATE USER 'citg_tv'@'%' IDENTIFIED BY '<secret>';
--   GRANT SELECT, INSERT, UPDATE, DELETE ON dining.tv_% TO 'citg_tv'@'%';
--
-- Engine/charset chosen for MariaDB / MySQL. Adjust if the dining DB differs.

SET NAMES utf8mb4;

-- Properties ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS tv_property (
    id              INT UNSIGNED    NOT NULL AUTO_INCREMENT,
    code            VARCHAR(16)     NOT NULL COMMENT 'CRHT, CRHM, CRBR...',
    name            VARCHAR(128)    NOT NULL,
    logo_url        VARCHAR(512)    NULL,
    photo_url       VARCHAR(512)    NULL,
    welcome_message VARCHAR(512)    NOT NULL DEFAULT '',
    hotelogix_ref   VARCHAR(64)     NULL COMMENT 'property id on the Hotelogix side',
    created_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_tv_property_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Rooms -----------------------------------------------------------------
CREATE TABLE IF NOT EXISTS tv_room (
    id              INT UNSIGNED    NOT NULL AUTO_INCREMENT,
    property_id     INT UNSIGNED    NOT NULL,
    room_number     VARCHAR(16)     NOT NULL,
    hotelogix_ref   VARCHAR(64)     NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_tv_room (property_id, room_number),
    CONSTRAINT fk_tv_room_property FOREIGN KEY (property_id)
        REFERENCES tv_property (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- One box per room ------------------------------------------------------
CREATE TABLE IF NOT EXISTS tv_device (
    id              INT UNSIGNED    NOT NULL AUTO_INCREMENT,
    room_id         INT UNSIGNED    NOT NULL,
    setup_code      VARCHAR(32)     NULL COMMENT 'one-time; NULLed once redeemed',
    token_hash      CHAR(64)        NULL COMMENT 'SHA-256 of the device token, never the token',
    serial_number   VARCHAR(64)     NULL,
    app_version     VARCHAR(16)     NULL,
    last_seen_at    TIMESTAMP       NULL,
    last_ip         VARCHAR(45)     NULL,
    last_error      VARCHAR(255)    NULL,
    revoked_at      TIMESTAMP       NULL,
    created_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_tv_device_room (room_id),
    UNIQUE KEY uq_tv_device_setup (setup_code),
    UNIQUE KEY uq_tv_device_token (token_hash),
    KEY ix_tv_device_last_seen (last_seen_at),
    CONSTRAINT fk_tv_device_room FOREIGN KEY (room_id)
        REFERENCES tv_room (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- What each room's TV should show --------------------------------------
-- The minimum guest data the TV needs, and nothing more. Cleared at check-out.
CREATE TABLE IF NOT EXISTS tv_room_state (
    room_id         INT UNSIGNED    NOT NULL,
    state           ENUM('occupied','vacant') NOT NULL DEFAULT 'vacant',
    version         BIGINT UNSIGNED NOT NULL DEFAULT 1 COMMENT 'bumped on every change',
    guest_name      VARCHAR(128)    NULL,
    check_in        DATE            NULL,
    check_out       DATE            NULL,
    folio_pin_hash  CHAR(60)        NULL COMMENT 'bcrypt; never the PIN itself',
    clear_apps      TINYINT(1)      NOT NULL DEFAULT 0,
    updated_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP
                                    ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (room_id),
    CONSTRAINT fk_tv_state_room FOREIGN KEY (room_id)
        REFERENCES tv_room (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Hotel info tiles, per property ----------------------------------------
CREATE TABLE IF NOT EXISTS tv_info_tile (
    id              INT UNSIGNED    NOT NULL AUTO_INCREMENT,
    property_id     INT UNSIGNED    NOT NULL,
    sort_order      SMALLINT        NOT NULL DEFAULT 0,
    tile_key        VARCHAR(48)     NOT NULL COMMENT 'Dining, Wi-Fi, Check-out...',
    tile_value      VARCHAR(128)    NOT NULL,
    tile_detail     VARCHAR(255)    NULL,
    PRIMARY KEY (id),
    KEY ix_tv_info_property (property_id, sort_order),
    CONSTRAINT fk_tv_info_property FOREIGN KEY (property_id)
        REFERENCES tv_property (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- PIN lockout -----------------------------------------------------------
-- 5 failures in 10 minutes locks the bill for that room. Counted here, never
-- on the box.
CREATE TABLE IF NOT EXISTS tv_pin_attempt (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    room_id         INT UNSIGNED    NOT NULL,
    succeeded       TINYINT(1)      NOT NULL,
    attempted_at    TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY ix_tv_pin_room_time (room_id, attempted_at),
    CONSTRAINT fk_tv_pin_room FOREIGN KEY (room_id)
        REFERENCES tv_room (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Audit -----------------------------------------------------------------
-- Check-in / check-out / clear events, for the dashboard. No guest names:
-- the room and the event are enough to answer "did the TV update?".
CREATE TABLE IF NOT EXISTS tv_event_log (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    room_id         INT UNSIGNED    NOT NULL,
    event           VARCHAR(32)     NOT NULL COMMENT 'check_in, check_out, cleared, offline...',
    detail          VARCHAR(255)    NULL,
    created_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY ix_tv_event_room_time (room_id, created_at),
    CONSTRAINT fk_tv_event_room FOREIGN KEY (room_id)
        REFERENCES tv_room (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
