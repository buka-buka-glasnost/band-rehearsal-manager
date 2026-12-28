package com.bandrehearsal.bandrehearsalmanager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class GroupResourcesApiTests extends GroupTestSupport {

    private static final String ROOM = "{\"name\":\"Studio A\",\"address\":\"Main Street 5\",\"capacity\":6}";

    /** A group with one room, rehearsal, member and attendance record. */
    private record Fixture(Account leader, long group, long room, long rehearsal, long member, long attendance) {
        String url(String resource) { return "/groups/" + group + "/" + resource; }
    }

    private Fixture mine;

    @BeforeEach
    void createFixture() throws Exception {
        mine = fixture();
    }

    private Fixture fixture() throws Exception {
        Account leader = newAccount();
        long group = newGroup(leader);
        String base = "/groups/" + group;
        long room = createAs(leader, base + "/rooms", ROOM);
        long rehearsal = createAs(leader, base + "/rehearsals", rehearsal("2027-03-01", 120, room));
        long member = newMember(leader, group, "Mika");
        long attendance = createAs(leader, base + "/attendances", attendance(rehearsal, member));
        return new Fixture(leader, group, room, rehearsal, member, attendance);
    }

    private static String rehearsal(String date, int minutes, long room) {
        return "{\"date\":\"" + date + "\",\"durationMinutes\":" + minutes + ",\"roomId\":" + room + "}";
    }

    private static String attendance(long rehearsal, long member) {
        return "{\"rehearsalId\":" + rehearsal + ",\"memberId\":" + member + ",\"present\":true}";
    }

    private void expectWrites(Account account, int expected) throws Exception {
        String[][] resources = {
                {"rooms", String.valueOf(mine.room), ROOM},
                {"rehearsals", String.valueOf(mine.rehearsal), rehearsal("2027-03-02", 60, mine.room)},
                {"attendances", String.valueOf(mine.attendance), attendance(mine.rehearsal, mine.member)}};
        for (String[] r : resources) {
            send("POST", mine.url(r[0]), account, r[2]).andExpect(status().is(expected));
            send("PUT", mine.url(r[0]) + "/" + r[1], account, r[2]).andExpect(status().is(expected));
            send("DELETE", mine.url(r[0]) + "/" + r[1], account).andExpect(status().is(expected));
        }
    }

    @Test
    void outsiderGets404OnEveryPath() throws Exception {
        Account outsider = newAccount();
        for (String resource : new String[]{"rooms", "rehearsals", "attendances"}) {
            send("GET", mine.url(resource), outsider).andExpect(status().isNotFound());
        }
        expectWrites(outsider, 404);
    }

    @Test
    void memberCanReadButGets403OnWrites() throws Exception {
        Account member = newAccount();
        enroll(member, mine.group, "MEMBER");
        for (String resource : new String[]{"rooms", "rehearsals", "attendances"}) {
            send("GET", mine.url(resource), member).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        }
        expectWrites(member, 403);
    }

    @Test
    void responsesCarryTheRelatedRecords() throws Exception {
        send("GET", mine.url("attendances"), mine.leader).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].memberName").value("Mika"))
                .andExpect(jsonPath("$[0].present").value(true))
                .andExpect(jsonPath("$[0].rehearsal.date").value("2027-03-01"))
                .andExpect(jsonPath("$[0].rehearsal.groupName").value("Test group"))
                .andExpect(jsonPath("$[0].rehearsal.room.name").value("Studio A"));
    }

    @Test
    void leaderUpdatesRecords() throws Exception {
        send("PUT", mine.url("rooms") + "/" + mine.room, mine.leader,
                "{\"name\":\"Studio B\",\"address\":\"Main Street 6\",\"capacity\":7}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Studio B"));
        send("PUT", mine.url("rehearsals") + "/" + mine.rehearsal, mine.leader, rehearsal("2027-04-01", 90, mine.room))
                .andExpect(status().isOk()).andExpect(jsonPath("$.date").value("2027-04-01"));
        send("PUT", mine.url("attendances") + "/" + mine.attendance, mine.leader,
                "{\"rehearsalId\":" + mine.rehearsal + ",\"memberId\":" + mine.member + ",\"present\":false}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.present").value(false));
    }

    @Test
    void recordsOfAnotherGroupReturn404InThePath() throws Exception {
        Fixture other = fixture();
        String[][] resources = {
                {"rooms", String.valueOf(other.room), ROOM},
                {"rehearsals", String.valueOf(other.rehearsal), rehearsal("2027-03-02", 60, mine.room)},
                {"attendances", String.valueOf(other.attendance), attendance(mine.rehearsal, mine.member)}};
        for (String[] r : resources) {
            send("PUT", mine.url(r[0]) + "/" + r[1], mine.leader, r[2]).andExpect(status().isNotFound());
            send("DELETE", mine.url(r[0]) + "/" + r[1], mine.leader).andExpect(status().isNotFound());
        }
    }

    @Test
    void recordsOfAnotherGroupReturn400InTheBody() throws Exception {
        Fixture other = fixture();
        long spare = newMember(mine.leader, mine.group, "Spare");

        send("POST", mine.url("rehearsals"), mine.leader, rehearsal("2027-03-02", 60, other.room))
                .andExpect(status().isBadRequest());
        send("PUT", mine.url("rehearsals") + "/" + mine.rehearsal, mine.leader, rehearsal("2027-03-02", 60, other.room))
                .andExpect(status().isBadRequest());
        send("POST", mine.url("attendances"), mine.leader, attendance(other.rehearsal, spare))
                .andExpect(status().isBadRequest());
        send("POST", mine.url("attendances"), mine.leader, attendance(mine.rehearsal, other.member))
                .andExpect(status().isBadRequest());
        send("PUT", mine.url("attendances") + "/" + mine.attendance, mine.leader, attendance(mine.rehearsal, other.member))
                .andExpect(status().isBadRequest());
    }

    @Test
    void duplicateAttendanceReturns409() throws Exception {
        send("POST", mine.url("attendances"), mine.leader, attendance(mine.rehearsal, mine.member))
                .andExpect(status().isConflict());

        long second = newMember(mine.leader, mine.group, "Second");
        long id = createAs(mine.leader, mine.url("attendances"), attendance(mine.rehearsal, second));
        send("PUT", mine.url("attendances") + "/" + id, mine.leader, attendance(mine.rehearsal, mine.member))
                .andExpect(status().isConflict());
    }

    @Test
    void formerMemberCannotGetNewAttendanceButOldOnesCanBeCorrected() throws Exception {
        send("DELETE", mine.url("members") + "/" + mine.member, mine.leader).andExpect(status().isNoContent());
        long next = createAs(mine.leader, mine.url("rehearsals"), rehearsal("2027-03-08", 60, mine.room));

        send("POST", mine.url("attendances"), mine.leader, attendance(next, mine.member))
                .andExpect(status().isBadRequest());
        send("PUT", mine.url("attendances") + "/" + mine.attendance, mine.leader, attendance(mine.rehearsal, mine.member))
                .andExpect(status().isOk());
    }

    @Test
    void usedRecordsCannotBeDeletedUntilTheirUsersAre() throws Exception {
        send("DELETE", mine.url("rooms") + "/" + mine.room, mine.leader).andExpect(status().isConflict());
        send("DELETE", mine.url("rehearsals") + "/" + mine.rehearsal, mine.leader).andExpect(status().isConflict());

        send("DELETE", mine.url("attendances") + "/" + mine.attendance, mine.leader).andExpect(status().isNoContent());
        send("DELETE", mine.url("rehearsals") + "/" + mine.rehearsal, mine.leader).andExpect(status().isNoContent());
        send("DELETE", mine.url("rooms") + "/" + mine.room, mine.leader).andExpect(status().isNoContent());
    }

    @Test
    void upcomingListsOnlyMyActiveGroups() throws Exception {
        Fixture left = fixture();
        fixture(); // someone else's group
        enroll(mine.leader, left.group, "MEMBER");
        createAs(mine.leader, mine.url("rehearsals"), rehearsal("2027-02-01", 60, mine.room));
        createAs(left.leader, left.url("rehearsals"), rehearsal("2027-02-15", 60, left.room));

        send("GET", "/my/upcoming-rehearsals?from=2027-02-01", mine.leader).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].date", contains("2027-02-01", "2027-02-15", "2027-03-01", "2027-03-01")));
        send("GET", "/my/upcoming-rehearsals?from=2027-02-02", mine.leader).andExpect(jsonPath("$", hasSize(3)));

        send("POST", "/groups/" + left.group + "/leave", mine.leader).andExpect(status().isNoContent());
        send("GET", "/my/upcoming-rehearsals?from=2027-02-01", mine.leader)
                .andExpect(jsonPath("$[*].date", contains("2027-02-01", "2027-03-01")));
        send("GET", "/my/upcoming-rehearsals?from=nonsense", mine.leader).andExpect(status().isBadRequest());
        send("GET", "/my/upcoming-rehearsals", mine.leader).andExpect(status().isBadRequest());
        send("GET", "/my/upcoming-rehearsals?from=2027-02-01", null).andExpect(status().isUnauthorized());
    }

    @Test
    void invalidValuesReturn400WithFieldErrors() throws Exception {
        for (int minutes : new int[]{14, 721}) {
            send("POST", mine.url("rehearsals"), mine.leader, rehearsal("2027-03-02", minutes, mine.room))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.durationMinutes").exists());
        }
        for (int capacity : new int[]{0, 101}) {
            send("POST", mine.url("rooms"), mine.leader, "{\"name\":\"R\",\"address\":\"A\",\"capacity\":" + capacity + "}")
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.capacity").exists());
        }
        send("POST", mine.url("rehearsals"), mine.leader, "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.date").exists()).andExpect(jsonPath("$.errors.roomId").exists());
        send("POST", mine.url("attendances"), mine.leader, "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.memberId").exists()).andExpect(jsonPath("$.errors.present").exists());
    }
}
