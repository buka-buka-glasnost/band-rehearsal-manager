"use client";

import { useEffect, useRef, useState } from "react";
import { Notice } from "@/components/ui";
import api, { errorMessage } from "@/lib/api";
import { formatInstant } from "@/lib/format";
import { useGroup } from "@/lib/group";

// Lets a leader create, copy, replace and turn off the group's invite link
export default function InvitePanel() {
    const { group, reload: reloadGroups } = useGroup();
    const url = `/groups/${group.id}/invite`;
    // undefined while loading, null when there is no active link
    const [invite, setInvite] = useState(undefined);
    const [error, setError] = useState(null);
    const [copied, setCopied] = useState(false);
    const input = useRef(null);

    useEffect(() => {
        api.get(url)
            .then((response) => setInvite(response.data || null))
            .catch((e) => setError(errorMessage(e)));
    }, [url]);

    async function change(request) {
        setError(null);
        setCopied(false);
        try {
            const response = await request();
            setInvite(response.data || null);
        } catch (e) {
            setError(errorMessage(e));
            await reloadGroups();
        }
    }

    async function copy() {
        input.current.select();
        try {
            await navigator.clipboard.writeText(input.current.value);
            setCopied(true);
        } catch {
            // Clipboard not allowed (for example without HTTPS): the link stays selected for copying by hand
            setCopied(false);
        }
    }

    function handleReplace() {
        if (window.confirm("Create a new link? The current one stops working.")) change(() => api.post(url));
    }

    function handleRevoke() {
        if (window.confirm("Turn off the invite link? Nobody can join with it any more.")) change(() => api.delete(url));
    }

    return (
        <section className="editor" aria-labelledby="invite-title">
            <h2 id="invite-title">Invite members</h2>
            <Notice message={error} onDismiss={() => setError(null)} />
            {invite === null && (
                <>
                    <p>Send one link to everyone. They pick their name from the list below or add a new one.</p>
                    <div className="form-actions">
                        <button type="button" className="button primary" onClick={() => change(() => api.post(url))}>
                            Create invite link
                        </button>
                    </div>
                </>
            )}
            {invite && (
                <>
                    <label>
                        Invite link
                        <input ref={input} readOnly value={`${window.location.origin}/join/${invite.token}`}
                            onFocus={(event) => event.target.select()} />
                        <span className="field-help">
                            Works until {formatInstant(invite.expiresAt)}. Anyone who has it can join.
                        </span>
                    </label>
                    <div className="form-actions">
                        <button type="button" className="button primary" onClick={copy}>
                            {copied ? "Copied" : "Copy link"}
                        </button>
                        <button type="button" className="button" onClick={handleReplace}>New link</button>
                        <button type="button" className="button danger" onClick={handleRevoke}>Turn off</button>
                    </div>
                </>
            )}
        </section>
    );
}
