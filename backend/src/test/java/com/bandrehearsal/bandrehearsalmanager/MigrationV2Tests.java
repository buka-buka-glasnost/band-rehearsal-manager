package com.bandrehearsal.bandrehearsalmanager;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import javax.sql.DataSource;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs V2 on a separate schema filled with data from before groups existed.
 * Works on H2 and on MySQL, so CI checks the data copy on both.
 */
@SpringBootTest
@ActiveProfiles("test")
class MigrationV2Tests {

    private static final String S = "migration_test";

    @Autowired
    private DataSource dataSource;

    private JdbcTemplate db;

    @BeforeEach
    void migrateOldData() {
        db = new JdbcTemplate(dataSource);
        flyway("1").clean();
        flyway("1").migrate();
        run("INSERT INTO #.bands (id, name, genre, founded_year) VALUES (3, 'A', 'Rock', 2001), (7, 'B', 'Jazz', NULL)");
        run("INSERT INTO #.musicians (id, name, instrument) VALUES (1, 'M', 'Bass'), (2, 'N', 'Harp'), (3, 'P', 'Oboe')");
        run("INSERT INTO #.band_musicians (musician_id, band_id) VALUES (1, 3), (1, 7), (2, 7)");
        run("INSERT INTO #.rehearsal_rooms (id, name, address, capacity) VALUES (1, 'S', 'Street 1', 5), (2, 'T', 'Street 2', 6)");
        run("INSERT INTO #.rehearsals (id, date, duration_minutes, band_id, room_id) VALUES "
                + "(10, '2026-01-01', 60, 3, 1), (11, '2026-01-02', 90, 7, 1)");
        run("INSERT INTO #.attendances (id, present, musician_id, rehearsal_id) VALUES (20, TRUE, 1, 10), (21, FALSE, 2, 10)");
        run("INSERT INTO #.users (id, username, password, role) VALUES (1, 'boss', 'x', 'ADMIN'), (2, 'viewer', 'x', 'USER')");
        flyway("2").migrate();
    }

    @AfterEach
    void dropSchema() {
        flyway("2").clean();
    }

    @Test
    void keepsGroupIdsAndRehearsalCounts() {
        assertThat(db.queryForList("SELECT id FROM " + S + ".music_groups WHERE type = 'BAND' ORDER BY id", Long.class))
                .containsExactly(3L, 7L);
        assertThat(count("group_rehearsals")).isEqualTo(count("rehearsals")).isEqualTo(2);
        assertThat(count("group_attendances")).isEqualTo(count("attendances")).isEqualTo(2);
        assertThat(count("group_attendances WHERE present = TRUE")).isEqualTo(1);
    }

    @Test
    void adminLeadsEveryGroupAndUserLeadsNone() {
        assertThat(db.queryForList("SELECT group_id FROM " + S
                + ".group_members WHERE role = 'LEADER' AND user_id = 1 AND name = 'boss' ORDER BY group_id", Long.class))
                .containsExactly(3L, 7L);
        assertThat(count("group_members WHERE role = 'LEADER'")).isEqualTo(2);
        assertThat(count("group_members WHERE user_id = 2")).isZero();
    }

    @Test
    void musicianBecomesAMemberOfEachBand() {
        assertThat(members("role = 'MEMBER' AND active = TRUE")).containsExactly("3 M", "7 M", "7 N");
    }

    @Test
    void sharedRoomIsCopiedPerGroup() {
        assertThat(db.queryForList("SELECT CONCAT(group_id, ' ', name) FROM " + S
                + ".group_rooms ORDER BY group_id, name", String.class))
                .containsExactly("3 S", "3 T", "7 S", "7 T");
        assertThat(count("group_rehearsals r JOIN " + S + ".group_rooms o ON o.id = r.room_id "
                + "WHERE o.group_id = r.group_id AND o.name = 'S'")).isEqualTo(2);
    }

    @Test
    void outsiderAttendanceBecomesFormerMember() {
        assertThat(members("active = FALSE")).containsExactly("3 N");
        assertThat(count("group_attendances a JOIN " + S + ".group_members m ON m.id = a.member_id "
                + "WHERE m.name = 'N' AND m.group_id = 3 AND a.rehearsal_id = 10")).isEqualTo(1);
    }

    /** The schema gets the server's default character set, which is latin1 on a plain MariaDB. */
    @Test
    void newTablesStoreCyrillicWhateverTheDatabaseDefault() {
        db.update("INSERT INTO " + S + ".music_groups (name, type) VALUES (?, 'FOLK_ENSEMBLE')", "КУД „Ђердан“");
        assertThat(count("music_groups WHERE name = 'КУД „Ђердан“'")).isEqualTo(1);
    }

    @Test
    void oldTablesAreUntouched() {
        assertThat(count("musicians WHERE name = 'P'")).isEqualTo(1);
        assertThat(count("band_musicians")).isEqualTo(3);
    }

    private List<String> members(String where) {
        return db.queryForList("SELECT CONCAT(group_id, ' ', name) FROM " + S + ".group_members WHERE " + where
                + " ORDER BY group_id, name", String.class);
    }

    private int count(String from) {
        return db.queryForObject("SELECT COUNT(*) FROM " + S + "." + from, Integer.class);
    }

    private void run(String sql) {
        db.update(sql.replace("#", S));
    }

    private Flyway flyway(String target) {
        return Flyway.configure().dataSource(dataSource).schemas(S).createSchemas(true)
                .cleanDisabled(false).target(target).load();
    }
}
