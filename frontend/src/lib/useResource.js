"use client";

import { useCallback, useEffect, useState } from "react";
import api, { errorMessage } from "./api";
import { useGroup } from "./group";

/**
 * Loads one list, e.g. "/groups/5/rooms", and offers the calls that change it:
 *   GET and POST  {path}
 *   PUT, DELETE   {path}/{id}
 */
export function useResource(path) {
    const { reload: reloadGroups } = useGroup();
    const [items, setItems] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState(null);

    const reload = useCallback(async () => {
        try {
            const response = await api.get(path);
            setItems(response.data);
        } catch (e) {
            setError(errorMessage(e));
            if (isDenied(e)) await reloadGroups();
        } finally {
            setLoading(false);
        }
    }, [path, reloadGroups]);

    useEffect(() => {
        reload();
    }, [reload]);

    // Runs a change and reloads the list. Returns true on success.
    const run = useCallback(async (request) => {
        setError(null);
        try {
            await request();
            await reload();
            return true;
        } catch (e) {
            setError(errorMessage(e));
            if (isDenied(e)) await reloadGroups();
            return false;
        }
    }, [reload, reloadGroups]);

    // Creates the entity when it has no id, otherwise updates it
    const save = useCallback(({ id, ...body }) => run(() => (
        id == null ? api.post(path, body) : api.put(`${path}/${id}`, body)
    )), [path, run]);

    const remove = useCallback((id) => run(() => api.delete(`${path}/${id}`)), [path, run]);

    return { items, loading, error, setError, save, remove, run, reload };
}

// 403 or 404: the user may have been removed or lost their rights while the page was open
function isDenied(error) {
    return error.response?.status === 403 || error.response?.status === 404;
}

export function useGroupResource(resource) {
    const { group } = useGroup();
    return useResource(`/groups/${group.id}/${resource}`);
}
