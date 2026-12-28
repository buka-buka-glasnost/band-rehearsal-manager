"use client";

import { usePathname } from "next/navigation";
import { createContext, useCallback, useContext, useEffect, useMemo, useState } from "react";
import api, { errorMessage } from "./api";

const GroupContext = createContext(null);

// Loads the user's groups and works out from the address which one is open.
// Mounted only while someone is logged in.
export function GroupProvider({ children }) {
    const pathname = usePathname();
    const [groups, setGroups] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState(null);

    const reload = useCallback(async () => {
        try {
            const response = await api.get("/groups");
            setGroups(response.data);
            setError(null);
        } catch (e) {
            setError(errorMessage(e));
        } finally {
            setLoading(false);
        }
    }, []);

    useEffect(() => {
        reload();
    }, [reload]);

    const openId = Number(pathname.match(/^\/groups\/(\d+)(?:\/|$)/)?.[1]);

    const value = useMemo(() => {
        // null when no group is open, or when the user is not (or no longer) a member of it
        const group = groups.find((candidate) => candidate.id === openId) ?? null;
        return { groups, group, isLeader: group?.myRole === "LEADER", loading, error, reload };
    }, [groups, openId, loading, error, reload]);

    return <GroupContext.Provider value={value}>{children}</GroupContext.Provider>;
}

export function useGroup() {
    const context = useContext(GroupContext);
    if (!context) {
        throw new Error("useGroup must be used inside <GroupProvider>");
    }
    return context;
}

export const GROUP_TYPES = {
    BAND: "Band",
    FOLK_ENSEMBLE: "Folk ensemble",
    CHOIR: "Choir",
    ORCHESTRA: "Orchestra",
    OTHER: "Other",
};
