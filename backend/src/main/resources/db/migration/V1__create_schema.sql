-- Initial schema. Never edit this file once it has run anywhere: add V2__..., V3__... instead.
--
-- IF NOT EXISTS lets databases created before Flyway (from band_manager.sql or by Hibernate)
-- pass through this migration unchanged.

CREATE TABLE IF NOT EXISTS bands (
    id           BIGINT NOT NULL AUTO_INCREMENT,
    founded_year INT,
    genre        VARCHAR(255),
    name         VARCHAR(255),
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS musicians (
    id         BIGINT NOT NULL AUTO_INCREMENT,
    instrument VARCHAR(255),
    name       VARCHAR(255),
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS band_musicians (
    musician_id BIGINT NOT NULL,
    band_id     BIGINT NOT NULL,
    PRIMARY KEY (musician_id, band_id),
    CONSTRAINT fk_band_musicians_musician FOREIGN KEY (musician_id) REFERENCES musicians (id),
    CONSTRAINT fk_band_musicians_band FOREIGN KEY (band_id) REFERENCES bands (id)
);

CREATE TABLE IF NOT EXISTS rehearsal_rooms (
    id       BIGINT NOT NULL AUTO_INCREMENT,
    address  VARCHAR(255),
    capacity INT,
    name     VARCHAR(255),
    PRIMARY KEY (id)
);

CREATE TABLE IF NOT EXISTS rehearsals (
    id               BIGINT NOT NULL AUTO_INCREMENT,
    date             DATE,
    duration_minutes INT,
    band_id          BIGINT,
    room_id          BIGINT,
    PRIMARY KEY (id),
    CONSTRAINT fk_rehearsals_band FOREIGN KEY (band_id) REFERENCES bands (id),
    CONSTRAINT fk_rehearsals_room FOREIGN KEY (room_id) REFERENCES rehearsal_rooms (id)
);

CREATE TABLE IF NOT EXISTS attendances (
    id           BIGINT NOT NULL AUTO_INCREMENT,
    present      BIT(1),
    musician_id  BIGINT,
    rehearsal_id BIGINT,
    PRIMARY KEY (id),
    CONSTRAINT fk_attendances_musician FOREIGN KEY (musician_id) REFERENCES musicians (id),
    CONSTRAINT fk_attendances_rehearsal FOREIGN KEY (rehearsal_id) REFERENCES rehearsals (id)
);

CREATE TABLE IF NOT EXISTS users (
    id       BIGINT       NOT NULL AUTO_INCREMENT,
    password VARCHAR(255) NOT NULL,
    role     VARCHAR(20)  NOT NULL,
    username VARCHAR(50)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_username UNIQUE (username)
);

CREATE TABLE IF NOT EXISTS refresh_tokens (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    created_at DATETIME(6) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    revoked    BIT(1)      NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    user_id    BIGINT      NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_refresh_tokens_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users (id)
);
