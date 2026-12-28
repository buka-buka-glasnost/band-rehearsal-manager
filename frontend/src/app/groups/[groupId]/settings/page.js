"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import GroupFields from "@/components/GroupFields";
import { Notice, PageHeader } from "@/components/ui";
import api, { errorMessage } from "@/lib/api";
import { toNumberOrNull } from "@/lib/format";
import { useGroup } from "@/lib/group";

export default function SettingsPage() {
    const { group, isLeader, reload } = useGroup();
    const router = useRouter();
    const [form, setForm] = useState({
        name: group.name, type: group.type, genre: group.genre ?? "", foundedYear: group.foundedYear ?? "",
    });
    const [error, setError] = useState(null);
    const [saved, setSaved] = useState(false);

    async function run(request) {
        setError(null);
        setSaved(false);
        try {
            await request();
            return true;
        } catch (e) {
            setError(errorMessage(e));
            await reload();
            return false;
        }
    }

    async function handleSubmit(event) {
        event.preventDefault();
        const ok = await run(() => api.put(`/groups/${group.id}`, {
            ...form, foundedYear: toNumberOrNull(form.foundedYear),
        }));
        if (ok) {
            await reload();
            setSaved(true);
        }
    }

    // Go home first, so the group page does not flash "No access"
    async function goHome(request) {
        if (!await run(request)) return;
        router.replace("/");
        await reload();
    }

    function handleLeave() {
        if (!window.confirm(`Leave ${group.name}? You will need a new invite link to come back.`)) return;
        goHome(() => api.post(`/groups/${group.id}/leave`));
    }

    function handleDelete() {
        if (!window.confirm(`Delete ${group.name} with its members and rooms? This cannot be undone.`)) return;
        goHome(() => api.delete(`/groups/${group.id}`));
    }

    return (
        <>
            <PageHeader title="Settings" />
            <Notice message={error} onDismiss={() => setError(null)} />

            {isLeader && (
                <form className="editor" onSubmit={handleSubmit}>
                    <h2>About the group</h2>
                    <GroupFields form={form} setForm={(next) => { setSaved(false); setForm(next); }} />
                    <div className="form-actions">
                        <button type="submit" className="button primary">Save changes</button>
                        <span role="status" className="form-status">{saved && "Saved"}</span>
                    </div>
                </form>
            )}

            <h2 className="section-title">Leave the group</h2>
            <p className="read-only">
                You lose access, but your past attendance stays with the group.
                {isLeader && " If you are the only leader, make someone else a leader first."}
            </p>
            <button type="button" className="button danger" onClick={handleLeave}>Leave group</button>

            {isLeader && (
                <>
                    <h2 className="section-title">Delete the group</h2>
                    <p className="read-only">Only possible while the group has no rehearsals.</p>
                    <button type="button" className="button danger" onClick={handleDelete}>Delete group</button>
                </>
            )}
        </>
    );
}
