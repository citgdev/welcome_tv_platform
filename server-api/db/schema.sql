-- Guest Welcome TV — database schema
--
-- MOVED (2026-12-09): the Dining database is now hotel_system. The live
-- tables are the head dev's M_TVBox, T_GuestStay, M_WelcomeMessage plus
-- one-system-project/tv/sql/008_hotel_system_guest_tv.sql (M_TVHotelContent,
-- M_TVInfoTile, T_TVEventLog). No room table: rooms are room numbers. The
-- tv_ tables below and in 001-007 are the earlier design, kept for reference.
--
-- BUILT (2026-12-05): the live tables are in the dining system,
-- one-system-project/tv/sql/001_guest_tv_tables.sql (tv_property.id is the
-- hotel ID = M_Branch.BranchID; content, Wi-Fi, birthday and tile
-- translation columns added there). This file is the original design.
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
    id              INT UNSIGNED    NOT NULL COMMENT 'the hotel ID: the branch''s M_Branch.BranchID in the dining DB (85 = CRHT); given to each box at setup and sent to the TV as hotel_id, which picks its built-in photo',
    code            VARCHAR(16)     NOT NULL COMMENT 'CRHT, CRSM...; for staff, the TV does not use it',
    name            VARCHAR(128)    NOT NULL,
    dining_url      VARCHAR(512)    NULL COMMENT 'online ordering site, QR in the Dining pop-up',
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
    is_active       TINYINT(1)      NOT NULL DEFAULT 1 COMMENT '0 = no longer in Hotelogix''s room list (kept, never deleted)',
    PRIMARY KEY (id),
    UNIQUE KEY uq_tv_room (property_id, room_number),
    CONSTRAINT fk_tv_room_property FOREIGN KEY (property_id)
        REFERENCES tv_property (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- One box per room. A box adds itself here; staff then pick its room. ---
CREATE TABLE IF NOT EXISTS tv_device (
    id              INT UNSIGNED    NOT NULL AUTO_INCREMENT,
    property_id     INT UNSIGNED    NOT NULL COMMENT 'the hotel the box was set up for (hotel_id at register); only that hotel''s staff see it, and only its rooms can be picked',
    room_id         INT UNSIGNED    NULL COMMENT 'NULL until staff assign the box to a room in the dashboard',
    box_id          VARCHAR(64)     NOT NULL COMMENT 'BOX-<Android ID>, sent by the box when it registers itself',
    token_hash      CHAR(64)        NULL COMMENT 'SHA-256 of the device token, never the token',
    serial_number   VARCHAR(64)     NULL,
    app_version     VARCHAR(16)     NULL,
    last_seen_at    TIMESTAMP       NULL,
    last_ip         VARCHAR(45)     NULL COMMENT 'the box''s hotel-network address, from its heartbeat',
    last_error      VARCHAR(255)    NULL,
    revoked_at      TIMESTAMP       NULL,
    created_at      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_tv_device_room (room_id),
    UNIQUE KEY uq_tv_device_box (box_id),
    UNIQUE KEY uq_tv_device_token (token_hash),
    KEY ix_tv_device_last_seen (last_seen_at),
    KEY ix_tv_device_property (property_id),
    CONSTRAINT fk_tv_device_property FOREIGN KEY (property_id)
        REFERENCES tv_property (id) ON DELETE CASCADE,
    CONSTRAINT fk_tv_device_room FOREIGN KEY (room_id)
        REFERENCES tv_room (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- What each room's TV should show --------------------------------------
-- The minimum guest data the TV needs, and nothing more. Cleared at check-out.
CREATE TABLE IF NOT EXISTS tv_room_state (
    room_id         INT UNSIGNED    NOT NULL,
    state           ENUM('occupied','vacant') NOT NULL DEFAULT 'vacant',
    version         BIGINT UNSIGNED NOT NULL DEFAULT 1 COMMENT 'bumped on every change',
    guest_name      VARCHAR(128)    NULL,
    check_in        DATETIME        NULL COMMENT 'hotel time, from Hotelogix',
    check_out       DATETIME        NULL COMMENT 'hotel time, from Hotelogix; the TV shows it on Hotel Info only',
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
    tile_key        VARCHAR(48)     NOT NULL COMMENT 'Dining, Pool & Gym, Spa... (no Check-out: the TV makes it from the guest''s check_out)',
    tile_value      VARCHAR(128)    NOT NULL,
    tile_detail     VARCHAR(255)    NULL,
    tile_role       VARCHAR(16)     NULL COMMENT 'dining = also the Welcome Dining button; one per property',
    PRIMARY KEY (id),
    KEY ix_tv_info_property (property_id, sort_order),
    CONSTRAINT fk_tv_info_property FOREIGN KEY (property_id)
        REFERENCES tv_property (id) ON DELETE CASCADE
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
