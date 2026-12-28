"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import GroupFields from "@/components/GroupFields";
import { Notice, PageHeader } from "@/components/ui";
import api, { errorMessage } from "@/lib/api";
import { useAuth } from "@/lib/auth";
import { toNumberOrNull } from "@/lib/format";
import { useGroup } from "@/lib/group";

export default function NewGroupPage() {
    const { user } = useAuth();
    const { reload } = useGroup();
    const router = useRouter();
    const [form, setForm] = useState({ name: "", type: "BAND", genre: "", foundedYear: "", myName: user.username });
    const [error, setError] = useState(null);
    const [submitting, setSubmitting] = useState(false);

    async function handleSubmit(event) {
        event.preventDefault();
        setError(null);
        setSubmitting(true);
        try {
            const response = await api.post("/groups", { ...form, foundedYear: toNumberOrNull(form.foundedYear) });
            await reload();
            // The next thing a leader does is bring people in
            router.push(`/groups/${response.data.id}/members`);
        } catch (e) {
            setError(errorMessage(e));
            setSubmitting(false);
        }
    }

    return (
        <>
            <PageHeader title="New group" />
            <Notice message={error} onDismiss={() => setError(null)} />
            <form className="editor" onSubmit={handleSubmit}>
                <GroupFields form={form} setForm={setForm}>
                    <label>
                        Your name in the group
                        <input
                            required
                            maxLength={255}
                            value={form.myName}
                            onChange={(event) => setForm({ ...form, myName: event.target.value })}
                        />
                    </label>
                </GroupFields>
                <div className="form-actions">
                    <button type="submit" className="button primary" disabled={submitting}>
                        {submitting ? "Creating…" : "Create group"}
                    </button>
                </div>
            </form>
        </>
    );
}
