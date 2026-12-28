package com.bandrehearsal.bandrehearsalmanager;

import com.bandrehearsal.bandrehearsalmanager.config.DataInitializer;
import com.bandrehearsal.bandrehearsalmanager.config.SeedProperties;
import com.bandrehearsal.bandrehearsalmanager.repositories.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/** Each test starts without any groups and is rolled back afterwards. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
@ExtendWith(OutputCaptureExtension.class)
class DataInitializerTests {

    @Autowired private JdbcTemplate db;
    @Autowired private EntityManager entityManager;
    @Autowired private IAppUserRepository users;
    @Autowired private IMusicGroupRepository groups;
    @Autowired private IMemberRepository members;
    @Autowired private IGroupRoomRepository rooms;
    @Autowired private IGroupRehearsalRepository rehearsals;
    @Autowired private PasswordEncoder passwordEncoder;

    @BeforeEach
    void removeGroups() {
        for (String table : new String[]{"group_attendances", "group_rehearsals", "group_rooms", "group_invites",
                "group_members", "music_groups"}) {
            db.update("DELETE FROM " + table);
        }
    }

    private void start(boolean seedEnabled) {
        var seed = new SeedProperties(seedEnabled, "admin", "admin123", "user", "user123");
        new DataInitializer(seed, users, groups, members, rooms, rehearsals, passwordEncoder).run();
        entityManager.flush();
    }

    private int count(String from) {
        return db.queryForObject("SELECT COUNT(*) FROM " + from, Integer.class);
    }

    private int leaders(String username) {
        return count("group_members m JOIN users u ON u.id = m.user_id WHERE m.role = 'LEADER' AND u.username = '"
                + username + "'");
    }

    @Test
    void seedCreatesDemoGroupOnlyWhenNoneExist() {
        start(true);
        start(true);

        assertThat(count("music_groups WHERE name = 'Plastic Elastic Fantastic'")).isEqualTo(1);
        assertThat(count("music_groups")).isEqualTo(1);
        assertThat(leaders("admin")).isEqualTo(1);
        assertThat(count("group_members WHERE role = 'MEMBER' AND user_id IS NOT NULL")).isEqualTo(1);
        assertThat(count("group_members WHERE user_id IS NULL")).isEqualTo(2);
        assertThat(count("group_rehearsals WHERE date > CURRENT_DATE")).isEqualTo(2);
    }

    @Test
    void seedGivesLeaderlessGroupsTheDemoAdmin() {
        db.update("INSERT INTO music_groups (name, type) VALUES ('Old band', 'BAND')");
        start(true);

        assertThat(count("music_groups")).isEqualTo(1);
        assertThat(leaders("admin")).isEqualTo(1);
    }

    @Test
    void withoutSeedLeaderlessGroupsAreLoggedOnly(CapturedOutput output) {
        db.update("INSERT INTO music_groups (name, type) VALUES ('Old band', 'BAND')");
        start(false);

        assertThat(count("group_members")).isZero();
        assertThat(output).contains("Old band").contains("has no leader");
    }

    @Test
    void withoutSeedNothingIsCreated() {
        start(false);
        assertThat(count("music_groups")).isZero();
    }
}
