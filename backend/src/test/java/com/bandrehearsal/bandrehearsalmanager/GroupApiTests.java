package com.bandrehearsal.bandrehearsalmanager;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class GroupApiTests extends GroupTestSupport {

    private static final String UPDATE = "{\"name\":\"Renamed\",\"type\":\"CHOIR\"}";

    @Test
    void groupsNeedALogin() throws Exception {
        send("GET", "/groups", null).andExpect(status().isUnauthorized());
    }

    @Test
    void creatorBecomesLeader() throws Exception {
        Account ana = newAccount();
        long id = createAs(ana, "/groups", "{\"name\":\"Kolo\",\"type\":\"FOLK_ENSEMBLE\",\"myName\":\"Ana\"}");

        send("GET", "/groups/" + id, ana).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Kolo"))
                .andExpect(jsonPath("$.type").value("FOLK_ENSEMBLE"))
                .andExpect(jsonPath("$.myRole").value("LEADER"))
                .andExpect(jsonPath("$.myMemberId").value((int) memberId(ana, id)));
        send("GET", "/groups/" + id + "/members", ana)
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Ana"))
                .andExpect(jsonPath("$[0].hasAccount").value(true));
    }

    @Test
    void invalidGroupIsRejected() throws Exception {
        send("POST", "/groups", newAccount(), "{\"name\":\" \",\"foundedYear\":1800}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.type").exists())
                .andExpect(jsonPath("$.errors.myName").exists())
                .andExpect(jsonPath("$.errors.foundedYear").exists());
    }

    @Test
    void malformedRequestsReturn400() throws Exception {
        send("POST", "/groups", newAccount(), "{ not json").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Request body is missing or malformed"));
        send("GET", "/groups/abc", newAccount()).andExpect(status().isBadRequest());
    }

    @Test
    void listShowsOnlyMyGroups() throws Exception {
        Account ana = newAccount();
        Account ben = newAccount();
        long anas = newGroup(ana);
        newGroup(ben);

        send("GET", "/groups", ana).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value((int) anas));
        send("GET", "/groups", newAccount()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void outsiderGets404AsIfTheGroupDidNotExist() throws Exception {
        long id = newGroup(newAccount());
        Account outsider = newAccount();

        send("GET", "/groups/" + id, outsider).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Group with id " + id + " not found"));
        send("PUT", "/groups/" + id, outsider, UPDATE).andExpect(status().isNotFound());
        send("DELETE", "/groups/" + id, outsider).andExpect(status().isNotFound());
        send("POST", "/groups/" + id + "/leave", outsider).andExpect(status().isNotFound());
        send("GET", "/groups/999999", outsider)
                .andExpect(jsonPath("$.detail").value("Group with id 999999 not found"));
    }

    @Test
    void memberCanReadButGets403OnWrites() throws Exception {
        long id = newGroup(newAccount());
        Account member = newAccount();
        enroll(member, id, "MEMBER");

        send("GET", "/groups/" + id, member).andExpect(status().isOk())
                .andExpect(jsonPath("$.myRole").value("MEMBER"));
        send("PUT", "/groups/" + id, member, UPDATE).andExpect(status().isForbidden());
        send("DELETE", "/groups/" + id, member).andExpect(status().isForbidden());
    }

    @Test
    void leaderUpdatesAndDeletesAGroup() throws Exception {
        Account ana = newAccount();
        long id = newGroup(ana);
        newMember(ana, id, "Without account");

        send("PUT", "/groups/" + id, ana, UPDATE).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Renamed"))
                .andExpect(jsonPath("$.type").value("CHOIR"));
        send("DELETE", "/groups/" + id, ana).andExpect(status().isNoContent());
        send("GET", "/groups/" + id, ana).andExpect(status().isNotFound());
    }

    @Test
    void groupWithRehearsalsCannotBeDeleted() throws Exception {
        Account ana = newAccount();
        long id = newGroup(ana);
        giveHistory(id, memberId(ana, id));

        send("DELETE", "/groups/" + id, ana).andExpect(status().isConflict());
    }

    @Test
    void serbianNamesRoundTrip() throws Exception {
        Account ana = newAccount();
        long id = createAs(ana, "/groups",
                "{\"name\":\"КУД „Ђердан“\",\"type\":\"FOLK_ENSEMBLE\",\"myName\":\"Žika Šćepanović\"}");

        String groups = send("GET", "/groups", ana).andReturn().getResponse()
                .getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        String members = send("GET", "/groups/" + id + "/members", ana).andReturn().getResponse()
                .getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        org.assertj.core.api.Assertions.assertThat(groups).contains("КУД „Ђердан“");
        org.assertj.core.api.Assertions.assertThat(members).contains("Žika Šćepanović");
    }
}
