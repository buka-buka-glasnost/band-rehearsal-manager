-- Bands become groups with members, rooms, rehearsals and attendance of their own.
-- The old tables are copied, not changed, so they stay as a safety net.
-- The character set is explicit because an older database may default to latin1, which cannot store Cyrillic.

CREATE TABLE music_groups (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    name         VARCHAR(255) NOT NULL,
    type         VARCHAR(20)  NOT NULL,
    genre        VARCHAR(255),
    founded_year INT,
    PRIMARY KEY (id)
) DEFAULT CHARACTER SET utf8mb4;

CREATE TABLE group_members (
    id                 BIGINT       NOT NULL AUTO_INCREMENT,
    group_id           BIGINT       NOT NULL,
    user_id            BIGINT,
    name               VARCHAR(255) NOT NULL,
    instrument         VARCHAR(255),
    role               VARCHAR(20)  NOT NULL,
    active             BIT(1)       NOT NULL,
    version            BIGINT       NOT NULL DEFAULT 0,
    legacy_musician_id BIGINT,
    PRIMARY KEY (id),
    CONSTRAINT uk_group_members_user UNIQUE (group_id, user_id),
    CONSTRAINT fk_group_members_group FOREIGN KEY (group_id) REFERENCES music_groups (id),
    CONSTRAINT fk_group_members_user FOREIGN KEY (user_id) REFERENCES users (id)
) DEFAULT CHARACTER SET utf8mb4;

CREATE TABLE group_rooms (
    id             BIGINT NOT NULL AUTO_INCREMENT,
    group_id       BIGINT NOT NULL,
    name           VARCHAR(255),
    address        VARCHAR(255),
    capacity       INT,
    legacy_room_id BIGINT,
    PRIMARY KEY (id),
    CONSTRAINT fk_group_rooms_group FOREIGN KEY (group_id) REFERENCES music_groups (id)
) DEFAULT CHARACTER SET utf8mb4;

CREATE TABLE group_rehearsals (
    id               BIGINT NOT NULL AUTO_INCREMENT,
    group_id         BIGINT NOT NULL,
    room_id          BIGINT,
    date             DATE,
    duration_minutes INT,
    PRIMARY KEY (id),
    CONSTRAINT fk_group_rehearsals_group FOREIGN KEY (group_id) REFERENCES music_groups (id),
    CONSTRAINT fk_group_rehearsals_room FOREIGN KEY (room_id) REFERENCES group_rooms (id)
) DEFAULT CHARACTER SET utf8mb4;

CREATE TABLE group_attendances (
    id           BIGINT NOT NULL AUTO_INCREMENT,
    rehearsal_id BIGINT NOT NULL,
    member_id    BIGINT NOT NULL,
    present      BIT(1) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_group_attendances UNIQUE (rehearsal_id, member_id),
    CONSTRAINT fk_group_attendances_rehearsal FOREIGN KEY (rehearsal_id) REFERENCES group_rehearsals (id),
    CONSTRAINT fk_group_attendances_member FOREIGN KEY (member_id) REFERENCES group_members (id)
) DEFAULT CHARACTER SET utf8mb4;

-- One active invite link per group
CREATE TABLE group_invites (
    group_id   BIGINT      NOT NULL,
    token      VARCHAR(64) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    PRIMARY KEY (group_id),
    CONSTRAINT uk_group_invites_token UNIQUE (token),
    CONSTRAINT fk_group_invites_group FOREIGN KEY (group_id) REFERENCES music_groups (id)
) DEFAULT CHARACTER SET utf8mb4;

-- Bands keep their ids
INSERT INTO music_groups (id, name, type, genre, founded_year)
SELECT id, COALESCE(name, 'Unnamed'), 'BAND', genre, founded_year FROM bands;

-- Admins lead every existing group
INSERT INTO group_members (group_id, user_id, name, role, active)
SELECT g.id, u.id, u.username, 'LEADER', TRUE
FROM music_groups g CROSS JOIN users u
WHERE u.role = 'ADMIN';

INSERT INTO group_members (group_id, name, instrument, role, active, legacy_musician_id)
SELECT bm.band_id, COALESCE(m.name, 'Unnamed'), m.instrument, 'MEMBER', TRUE, m.id
FROM band_musicians bm JOIN musicians m ON m.id = bm.musician_id;

-- Someone with attendance at a band they are not in becomes a former member of it
INSERT INTO group_members (group_id, name, instrument, role, active, legacy_musician_id)
SELECT DISTINCT r.band_id, COALESCE(m.name, 'Unnamed'), m.instrument, 'MEMBER', FALSE, m.id
FROM attendances a
         JOIN rehearsals r ON r.id = a.rehearsal_id
         JOIN musicians m ON m.id = a.musician_id
WHERE r.band_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM band_musicians bm WHERE bm.band_id = r.band_id AND bm.musician_id = m.id);

-- Rooms were shared: each group gets its own copy of the rooms it used, and of the unused ones
INSERT INTO group_rooms (group_id, name, address, capacity, legacy_room_id)
SELECT g.id, o.name, o.address, o.capacity, o.id
FROM music_groups g CROSS JOIN rehearsal_rooms o
WHERE EXISTS (SELECT 1 FROM rehearsals r WHERE r.room_id = o.id AND r.band_id = g.id)
   OR NOT EXISTS (SELECT 1 FROM rehearsals r WHERE r.room_id = o.id AND r.band_id IS NOT NULL);

INSERT INTO group_rehearsals (id, group_id, room_id, date, duration_minutes)
SELECT r.id, r.band_id, o.id, r.date, r.duration_minutes
FROM rehearsals r
         LEFT JOIN group_rooms o ON o.legacy_room_id = r.room_id AND o.group_id = r.band_id
WHERE r.band_id IS NOT NULL;

-- If the same person was recorded twice for one rehearsal, the newer record wins
INSERT INTO group_attendances (id, rehearsal_id, member_id, present)
SELECT a.id, a.rehearsal_id, m.id, COALESCE(a.present, FALSE)
FROM attendances a
         JOIN group_rehearsals r ON r.id = a.rehearsal_id
         JOIN group_members m ON m.group_id = r.group_id AND m.legacy_musician_id = a.musician_id
WHERE NOT EXISTS (SELECT 1 FROM attendances newer
                  WHERE newer.rehearsal_id = a.rehearsal_id
                    AND newer.musician_id = a.musician_id
                    AND newer.id > a.id);

ALTER TABLE group_members DROP COLUMN legacy_musician_id;
ALTER TABLE group_rooms DROP COLUMN legacy_room_id;
