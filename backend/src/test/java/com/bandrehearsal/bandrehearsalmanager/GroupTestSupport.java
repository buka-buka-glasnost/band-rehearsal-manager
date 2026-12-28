package com.bandrehearsal.bandrehearsalmanager;

import com.jayway.jsonpath.JsonPath;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Helpers for tests about groups: fresh accounts, groups and members. */
abstract class GroupTestSupport extends ApiTestSupport {

    /** A registered account and its access token. */
    protected record Account(String username, String token) {
    }

    @Autowired
    protected JdbcTemplate db;

    protected Account newAccount() throws Exception {
        String username = "u" + UUID.randomUUID().toString().substring(0, 12);
        String body = mvc.perform(post("/auth/register").contentType(APPLICATION_JSON)
                        .content(credentials(username, "test-password")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return new Account(username, JsonPath.read(body, "$.accessToken"));
    }

    protected ResultActions send(String method, String url, Account account, String json) throws Exception {
        MockHttpServletRequestBuilder request = request(HttpMethod.valueOf(method), url)
                .characterEncoding(StandardCharsets.UTF_8);
        if (account != null) request.header(AUTHORIZATION, bearer(account.token()));
        if (json != null) request.contentType(APPLICATION_JSON).content(json);
        return mvc.perform(request);
    }

    protected ResultActions send(String method, String url, Account account) throws Exception {
        return send(method, url, account, null);
    }

    /** Sends the request, expects 201 and returns the new id. */
    protected long createAs(Account account, String url, String json) throws Exception {
        String body = send("POST", url, account, json).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    protected long newGroup(Account leader) throws Exception {
        return createAs(leader, "/groups", "{\"name\":\"Test group\",\"type\":\"BAND\",\"myName\":\"Leader\"}");
    }

    protected long newMember(Account leader, long groupId, String name) throws Exception {
        return createAs(leader, "/groups/" + groupId + "/members", "{\"name\":\"" + name + "\"}");
    }

    /** Puts an account into the group directly in the database and returns the member id. */
    protected long enroll(Account account, long groupId, String role) {
        db.update("INSERT INTO group_members (group_id, user_id, name, role, active) "
                + "SELECT ?, id, username, ?, TRUE FROM users WHERE username = ?", groupId, role, account.username());
        return memberId(account, groupId);
    }

    protected long memberId(Account account, long groupId) {
        return db.queryForObject("SELECT m.id FROM group_members m JOIN users u ON u.id = m.user_id "
                + "WHERE m.group_id = ? AND u.username = ?", Long.class, groupId, account.username());
    }

    /** Records attendance directly in the database, so the member has history. */
    protected void giveHistory(long groupId, long memberId) {
        db.update("INSERT INTO group_rehearsals (group_id, date, duration_minutes) VALUES (?, '2026-01-01', 60)", groupId);
        Long rehearsalId = db.queryForObject("SELECT MAX(id) FROM group_rehearsals WHERE group_id = ?", Long.class, groupId);
        db.update("INSERT INTO group_attendances (rehearsal_id, member_id, present) VALUES (?, ?, TRUE)", rehearsalId, memberId);
    }

    /** Runs the calls at the same moment and returns their HTTP statuses, sorted. */
    protected static List<Integer> atOnce(List<Callable<Integer>> calls) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(calls.size());
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<Integer>> results = calls.stream().map(call -> pool.submit(() -> {
                start.await();
                return call.call();
            })).toList();
            start.countDown();
            List<Integer> statuses = new java.util.ArrayList<>();
            for (Future<Integer> result : results) statuses.add(result.get());
            return statuses.stream().sorted().toList();
        } finally {
            pool.shutdownNow();
        }
    }

    protected Callable<Integer> call(String method, String url, Account account, String json) {
        return () -> send(method, url, account, json).andReturn().getResponse().getStatus();
    }
}
