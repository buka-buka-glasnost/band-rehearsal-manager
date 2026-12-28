"use client";

import { useEffect, useState } from "react";
import { nextQuery } from "./nextPath";

// The "?next=..." of the current page, so switching between login and register keeps it.
// Read after mounting, because the page itself is prerendered without a query.
export function useNextQuery() {
    const [query, setQuery] = useState("");
    useEffect(() => {
        setQuery(nextQuery(new URLSearchParams(window.location.search).get("next")));
    }, []);
    return query;
}
