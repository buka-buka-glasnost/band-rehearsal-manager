package com.bandrehearsal.bandrehearsalmanager;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class InviteApiTests extends GroupTestSupport {

    private static final String INVALID = "This invite link is no longer valid";
    private static final String NEW_NAME = "{\"name\":\"Newcomer\",\"instrument\":\"Violin\"}";

    private Account leader;
    private long groupId;
    private String invite;
    private String token;

    @BeforeEach
    void createInvite() throws Exception {
        leader = newAccount();
        groupId = newGroup(leader);
        invite = "/groups/" + groupId + "/invite";
        token = newToken();
    }

    private String newToken() throws Exception {
        return JsonPath.read(send("POST", invite, leader).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(), "$.token");
    }

    private static String claim(long memberId) {
        return "{\"memberId\":" + memberId + "}";
    }

    private void expectInvalid(String token) throws Exception {
        send("GET", "/invites/" + token, newAccount()).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value(INVALID));
        send("POST", "/invites/" + token + "/join", newAccount(), NEW_NAME).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value(INVALID));
    }

    @Test
    void leaderSeesTheSameLinkAgainAndItLastsSevenDays() throws Exception {
        String body = send("GET", invite, leader).andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value(token))
                .andReturn().getResponse().getContentAsString();
        Instant expiresAt = Instant.parse(JsonPath.read(body, "$.expiresAt"));
        assertThat(expiresAt).isCloseTo(Instant.now().plus(Duration.ofDays(7)), within(Duration.ofMinutes(1)));
        assertThat(token).hasSize(43);
    }

    @Test
    void onlyLeadersManageTheInvite() throws Exception {
        Account member = newAccount();
        enroll(member, groupId, "MEMBER");
        for (String method : new String[]{"GET", "POST", "DELETE"}) {
            send(method, invite, member).andExpect(status().isForbidden());
            send(method, invite, newAccount()).andExpect(status().isNotFound());
        }
    }

    @Test
    void previewRequiresLogin() throws Exception {
        send("GET", "/invites/" + token, null).andExpect(status().isUnauthorized());
        send("POST", "/invites/" + token + "/join", null, NEW_NAME).andExpect(status().isUnauthorized());
    }

    @Test
    void previewListsOnlyUnclaimedActiveMembers() throws Exception {
        long free = newMember(leader, groupId, "Free");
        long former = newMember(leader, groupId, "Former");
        giveHistory(groupId, former);
        send("DELETE", "/groups/" + groupId + "/members/" + former, leader).andExpect(status().isNoContent());

        send("GET", "/invites/" + token, newAccount()).andExpect(status().isOk())
                .andExpect(jsonPath("$.groupName").value("Test group"))
                .andExpect(jsonPath("$.alreadyMember").value(false))
                .andExpect(jsonPath("$.unclaimed", hasSize(1)))
                .andExpect(jsonPath("$.unclaimed[0].id").value((int) free));
        send("GET", "/invites/" + token, leader).andExpect(jsonPath("$.alreadyMember").value(true));
    }

    @Test
    void joinWithNewName() throws Exception {
        Account ben = newAccount();
        send("POST", "/invites/" + token + "/join", ben, NEW_NAME).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value((int) groupId))
                .andExpect(jsonPath("$.myRole").value("MEMBER"));
        send("GET", "/groups/" + groupId + "/members", ben).andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[?(@.name == 'Newcomer')].instrument").value("Violin"));
    }

    @Test
    void joinClaimsExistingNameAndItsHistory() throws Exception {
        long mika = newMember(leader, groupId, "Mika");
        giveHistory(groupId, mika);
        Account ben = newAccount();

        send("POST", "/invites/" + token + "/join", ben, claim(mika)).andExpect(status().isOk())
                .andExpect(jsonPath("$.myMemberId").value((int) mika))
                .andExpect(jsonPath("$.myRole").value("MEMBER"));
        send("GET", "/groups/" + groupId + "/attendances", ben)
                .andExpect(jsonPath("$[0].memberId").value((int) mika));
        send("GET", "/groups/" + groupId + "/members", ben).andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void joinNeedsANameOrAMember() throws Exception {
        send("POST", "/invites/" + token + "/join", newAccount(), "{}").andExpect(status().isBadRequest());
        send("POST", "/invites/" + token + "/join", newAccount(), "{\"name\":\"  \"}").andExpect(status().isBadRequest());
    }

    @Test
    void expiredReplacedRevokedAndUnknownLinksLookTheSame() throws Exception {
        expectInvalid("unknown");

        String second = newToken();
        assertThat(second).isNotEqualTo(token);
        expectInvalid(token);

        send("DELETE", invite, leader).andExpect(status().isNoContent());
        expectInvalid(second);
        send("GET", invite, leader).andExpect(status().isNoContent());

        String third = newToken();
        db.update("UPDATE group_invites SET expires_at = ? WHERE group_id = ?",
                Timestamp.from(Instant.now().minus(Duration.ofDays(1))), groupId);
        expectInvalid(third);
        send("GET", invite, leader).andExpect(status().isNoContent());
    }

    @Test
    void joiningTwiceKeepsOneMembership() throws Exception {
        for (int round = 0; round < 5; round++) {
            Account ben = newAccount();
            String join = "/invites/" + token + "/join";
            assertThat(atOnce(List.of(call("POST", join, ben, NEW_NAME), call("POST", join, ben, NEW_NAME))))
                    .containsExactly(200, 200);
            memberId(ben, groupId); // fails unless there is exactly one row
        }
        long free = newMember(leader, groupId, "Free");
        send("POST", "/invites/" + token + "/join", leader, claim(free)).andExpect(status().isOk())
                .andExpect(jsonPath("$.myRole").value("LEADER"));
    }

    @Test
    void twoPeopleClaimingOneNameOnlyOneSucceeds() throws Exception {
        for (int round = 0; round < 5; round++) {
            long mika = newMember(leader, groupId, "Mika");
            String join = "/invites/" + token + "/join";
            assertThat(atOnce(List.of(call("POST", join, newAccount(), claim(mika)),
                    call("POST", join, newAccount(), claim(mika))))).containsExactly(200, 409);
            send("POST", join, newAccount(), claim(mika)).andExpect(status().isConflict())
                    .andExpect(jsonPath("$.detail").value("Someone has already claimed that name"));
        }
    }

    @Test
    void cannotClaimFormerMemberOrMemberOfAnotherGroup() throws Exception {
        long former = newMember(leader, groupId, "Former");
        giveHistory(groupId, former);
        send("DELETE", "/groups/" + groupId + "/members/" + former, leader).andExpect(status().isNoContent());
        long foreign = newMember(leader, newGroup(leader), "Foreign");

        send("POST", "/invites/" + token + "/join", newAccount(), claim(former)).andExpect(status().isBadRequest());
        send("POST", "/invites/" + token + "/join", newAccount(), claim(foreign)).andExpect(status().isBadRequest());
    }

    @Test
    void groupWithAnInviteCanBeDeleted() throws Exception {
        send("DELETE", "/groups/" + groupId, leader).andExpect(status().isNoContent());
        expectInvalid(token);
    }
}
