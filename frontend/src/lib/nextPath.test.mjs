import assert from "node:assert/strict";
import { test } from "node:test";
import { nextQuery, safeNextPath } from "./nextPath.js";

const ORIGIN = "http://localhost:3000";

test("keeps a path inside the app", () => {
    assert.equal(safeNextPath("/join/abc", ORIGIN), "/join/abc");
    assert.equal(safeNextPath("/groups/5/rooms?x=1#y", ORIGIN), "/groups/5/rooms?x=1#y");
});

test("never leaves the app", () => {
    for (const value of ["https://example.com", "//example.com", "/\\example.com", "/\t/example.com",
        "javascript:alert(1)", "/.//example.com", "/..//example.com", "/a/..//example.com", "/%2e//example.com",
        "/./\\example.com", "example.com", "", null, undefined]) {
        assert.equal(safeNextPath(value, ORIGIN), "/", String(value));
    }
});

test("does not loop back to login or register", () => {
    assert.equal(safeNextPath("/login?next=/login", ORIGIN), "/");
    assert.equal(safeNextPath("/register", ORIGIN), "/");
});

test("nextQuery is empty for the home page and encodes the rest", () => {
    assert.equal(nextQuery("/"), "");
    assert.equal(nextQuery(null), "");
    assert.equal(nextQuery("/join/a b"), "?next=%2Fjoin%2Fa%20b");
});
