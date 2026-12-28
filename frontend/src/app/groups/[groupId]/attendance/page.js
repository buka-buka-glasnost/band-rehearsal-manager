"use client";

import { useState } from "react";
import { countLabel, formatDate } from "@/lib/format";
import { useGroup } from "@/lib/group";
import { useGroupResource } from "@/lib/useResource";
import { EmptyState, FormActions, Notice, PageHeader, ReadOnlyNote, RowActions } from "@/components/ui";

const EMPTY_FORM = { id: null, memberId: "", rehearsalId: "", present: true };

function rehearsalLabel(rehearsal) {
    return `${formatDate(rehearsal.date)}, ${rehearsal.room?.name ?? "no room"}`;
}

export default function AttendancePage() {
    const { isLeader } = useGroup();
    const attendances = useGroupResource("attendances");
    const members = useGroupResource("members");
    const rehearsals = useGroupResource("rehearsals");
    const [form, setForm] = useState(EMPTY_FORM);
    const editing = form.id !== null;

    const field = (name) => (event) => setForm({ ...form, [name]: event.target.value });

    // Newest rehearsal first
    const sorted = [...attendances.items].sort((a, b) =>
        (b.rehearsal?.date ?? "").localeCompare(a.rehearsal?.date ?? ""));
    // Former members appear only while one of their own records is being corrected
    const memberOptions = members.items.filter((member) => member.active || String(member.id) === form.memberId);
    const rehearsalOptions = [...rehearsals.items].sort((a, b) => b.date.localeCompare(a.date));

    async function handleSubmit(event) {
        event.preventDefault();
        const saved = await attendances.save({
            id: form.id,
            present: form.present,
            memberId: Number(form.memberId),
            rehearsalId: Number(form.rehearsalId),
        });
        if (saved) setForm(EMPTY_FORM);
    }

    function startEditing(attendance) {
        setForm({
            id: attendance.id,
            memberId: String(attendance.memberId),
            rehearsalId: String(attendance.rehearsal?.id ?? ""),
            present: Boolean(attendance.present),
        });
    }

    async function handleDelete(attendance) {
        const who = attendance.memberName;
        if (!window.confirm(`Delete the attendance record for ${who}?`)) return;
        if (await attendances.remove(attendance.id) && form.id === attendance.id) setForm(EMPTY_FORM);
    }

    const loadError = attendances.error ?? members.error ?? rehearsals.error;

    return (
        <>
            <PageHeader title="Attendance" note={countLabel(attendances.items.length, "record")} />
            <Notice
                message={loadError}
                onDismiss={() => { attendances.setError(null); members.setError(null); rehearsals.setError(null); }}
            />

            {isLeader ? (
                <form className="editor" onSubmit={handleSubmit}>
                    <h2>{editing ? "Edit attendance" : "Record attendance"}</h2>
                    <div className="fields">
                        <label>
                            Member
                            <select required value={form.memberId} onChange={field("memberId")}>
                                <option value="">Choose a member</option>
                                {memberOptions.map((member) => (
                                    <option key={member.id} value={member.id}>{member.name}</option>
                                ))}
                            </select>
                        </label>
                        <label>
                            Rehearsal
                            <select required value={form.rehearsalId} onChange={field("rehearsalId")}>
                                <option value="">Choose a rehearsal</option>
                                {rehearsalOptions.map((rehearsal) => (
                                    <option key={rehearsal.id} value={rehearsal.id}>{rehearsalLabel(rehearsal)}</option>
                                ))}
                            </select>
                        </label>
                        <label className="inline">
                            <input
                                type="checkbox"
                                checked={form.present}
                                onChange={(e) => setForm({ ...form, present: e.target.checked })}
                            />
                            Was present
                        </label>
                    </div>
                    <FormActions editing={editing} addLabel="Record attendance" onCancel={() => setForm(EMPTY_FORM)} />
                </form>
            ) : (
                <ReadOnlyNote />
            )}

            <div className="table-wrap">
                <table className="data">
                    <thead>
                        <tr>
                            <th scope="col">Rehearsal</th>
                            <th scope="col">Member</th>
                            <th scope="col">Status</th>
                            {isLeader && <th scope="col"><span className="sr-only">Actions</span></th>}
                        </tr>
                    </thead>
                    <tbody>
                        {sorted.map((attendance) => (
                            <tr key={attendance.id} className={form.id === attendance.id ? "is-editing" : undefined}>
                                <td className="nowrap">{formatDate(attendance.rehearsal?.date)}</td>
                                <td className="lead-cell">{attendance.memberName}</td>
                                <td>
                                    <span className="status" data-present={attendance.present ? "yes" : "no"}>
                                        {attendance.present ? "Present" : "Absent"}
                                    </span>
                                </td>
                                {isLeader && (
                                    <RowActions
                                        label={`attendance of ${attendance.memberName}`}
                                        onEdit={() => startEditing(attendance)}
                                        onDelete={() => handleDelete(attendance)}
                                    />
                                )}
                            </tr>
                        ))}
                    </tbody>
                </table>
            </div>
            {!attendances.loading && attendances.items.length === 0 && (
                <EmptyState leaderHint="Record the first one with the form above.">No attendance records yet.</EmptyState>
            )}
        </>
    );
}
