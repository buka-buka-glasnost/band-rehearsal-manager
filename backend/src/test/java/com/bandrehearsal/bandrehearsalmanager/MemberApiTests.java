package com.bandrehearsal.bandrehearsalmanager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class MemberApiTests extends GroupTestSupport {

    private static final String LAST_LEADER = "A group needs at least one leader";
    private static final String MEMBER_ROLE = "{\"role\":\"MEMBER\"}";
    private static final String LEADER_ROLE = "{\"role\":\"LEADER\"}";

    private Account leader;
    private long groupId;
    private String members;

    @BeforeEach
    void createGroup() throws Exception {
        leader = newAccount();
        groupId = newGroup(leader);
        members = "/groups/" + groupId + "/members";
    }

    private void expectWrites(Account account, long target, int expected) throws Exception {
        String one = members + "/" + target;
        send("POST", members, account, "{\"name\":\"X\"}").andExpect(status().is(expected));
        send("PUT", one, account, "{\"name\":\"X\"}").andExpect(status().is(expected));
        send("PUT", one + "/role", account, LEADER_ROLE).andExpect(status().is(expected));
        send("POST", one + "/unlink", account).andExpect(status().is(expected));
        send("POST", one + "/restore", account).andExpect(status().is(expected));
        send("DELETE", one, account).andExpect(status().is(expected));
    }

    @Test
    void outsiderGets404OnEveryPath() throws Exception {
        Account outsider = newAccount();
        send("GET", members, outsider).andExpect(status().isNotFound());
        expectWrites(outsider, newMember(leader, groupId, "Target"), 404);
    }

    @Test
    void memberGets403OnEveryWrite() throws Exception {
        Account member = newAccount();
        enroll(member, groupId, "MEMBER");
        send("GET", members, member).andExpect(status().isOk());
        expectWrites(member, newMember(leader, groupId, "Target"), 403);
    }

    @Test
    void memberIdFromAnotherGroupReturns404() throws Exception {
        Account other = newAccount();
        long foreign = newMember(other, newGroup(other), "Foreign");
        String one = members + "/" + foreign;

        send("PUT", one, leader, "{\"name\":\"X\"}").andExpect(status().isNotFound());
        send("PUT", one + "/role", leader, LEADER_ROLE).andExpect(status().isNotFound());
        send("POST", one + "/unlink", leader).andExpect(status().isNotFound());
        send("POST", one + "/restore", leader).andExpect(status().isNotFound());
        send("DELETE", one, leader).andExpect(status().isNotFound());
    }

    @Test
    void leaderAddsAndEditsAMemberWithoutAccount() throws Exception {
        long id = newMember(leader, groupId, "Mika");
        send("PUT", members + "/" + id, leader, "{\"name\":\"Mika M.\",\"instrument\":\"Tapan\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Mika M."))
                .andExpect(jsonPath("$.instrument").value("Tapan"))
                .andExpect(jsonPath("$.hasAccount").value(false))
                .andExpect(jsonPath("$.role").value("MEMBER"));
        send("POST", members, leader, "{\"name\":\"\"}").andExpect(status().isBadRequest());
    }

    @Test
    void lastLeaderCannotLeaveBeRemovedDemotedOrUnlinked() throws Exception {
        String me = members + "/" + memberId(leader, groupId);
        enroll(newAccount(), groupId, "MEMBER");

        send("POST", "/groups/" + groupId + "/leave", leader).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(LAST_LEADER));
        send("DELETE", me, leader).andExpect(status().isConflict());
        send("PUT", me + "/role", leader, MEMBER_ROLE).andExpect(status().isConflict());
        send("POST", me + "/unlink", leader).andExpect(status().isConflict());
        send("GET", members, leader).andExpect(status().isOk());
    }

    @Test
    void leaderCanLeaveOnceThereIsAnother() throws Exception {
        Account second = newAccount();
        long secondId = enroll(second, groupId, "MEMBER");
        send("PUT", members + "/" + secondId + "/role", leader, LEADER_ROLE).andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("LEADER"));

        send("POST", "/groups/" + groupId + "/leave", leader).andExpect(status().isNoContent());
        send("GET", "/groups/" + groupId, leader).andExpect(status().isNotFound());
        send("GET", "/groups/" + groupId, second).andExpect(jsonPath("$.myRole").value("LEADER"));
    }

    @Test
    void twoLeadersDemotingEachOtherLeaveOneLeader() throws Exception {
        for (int round = 0; round < 5; round++) {
            Account a = newAccount();
            Account b = newAccount();
            long group = newGroup(a);
            long bId = enroll(b, group, "LEADER");
            String base = "/groups/" + group + "/members/";

            List<Integer> statuses = atOnce(List.of(
                    call("PUT", base + bId + "/role", a, MEMBER_ROLE),
                    call("PUT", base + memberId(a, group) + "/role", b, MEMBER_ROLE)));

            assertThat(db.queryForObject("SELECT COUNT(*) FROM group_members WHERE group_id = ? AND role = 'LEADER'",
                    Integer.class, group)).isEqualTo(1);
            // The slower request is refused: as the last leader, or because its sender is no longer one
            assertThat(statuses.get(0)).isEqualTo(200);
            assertThat(statuses.get(1)).isIn(403, 409);
        }
    }

    @Test
    void memberWithoutAccountCannotBecomeLeader() throws Exception {
        long id = newMember(leader, groupId, "Mika");
        send("PUT", members + "/" + id + "/role", leader, LEADER_ROLE).andExpect(status().isConflict());
    }

    @Test
    void removedMemberLosesAccessAndKeepsHistory() throws Exception {
        Account member = newAccount();
        long id = enroll(member, groupId, "MEMBER");
        giveHistory(groupId, id);

        send("DELETE", members + "/" + id, leader).andExpect(status().isNoContent());
        send("GET", "/groups/" + groupId, member).andExpect(status().isNotFound());
        send("GET", members, leader)
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[?(@.id == " + id + ")].active").value(false))
                .andExpect(jsonPath("$[?(@.id == " + id + ")].hasAccount").value(false));
    }

    @Test
    void removedMemberWithoutHistoryIsDeleted() throws Exception {
        long id = newMember(leader, groupId, "Mika");
        send("DELETE", members + "/" + id, leader).andExpect(status().isNoContent());
        send("GET", members, leader).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void unlinkKeepsTheMemberButRemovesTheirAccess() throws Exception {
        Account member = newAccount();
        long id = enroll(member, groupId, "LEADER");

        send("POST", members + "/" + id + "/unlink", leader).andExpect(status().isOk())
                .andExpect(jsonPath("$.hasAccount").value(false))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.role").value("MEMBER"));
        send("GET", "/groups/" + groupId, member).andExpect(status().isNotFound());
    }

    @Test
    void restoreBringsMemberBackWithoutAccount() throws Exception {
        Account member = newAccount();
        long id = enroll(member, groupId, "MEMBER");
        giveHistory(groupId, id);
        send("DELETE", members + "/" + id, leader).andExpect(status().isNoContent());

        send("POST", members + "/" + id + "/restore", leader).andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.hasAccount").value(false));
        send("GET", "/groups/" + groupId, member).andExpect(status().isNotFound());
    }
}
