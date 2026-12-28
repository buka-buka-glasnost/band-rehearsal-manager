"use client";

import Link from "next/link";
import { useState } from "react";
import { countLabel, formatDate, formatDuration, todayIso, toNumberOrNull } from "@/lib/format";
import { useGroup } from "@/lib/group";
import { useGroupResource } from "@/lib/useResource";
import { EmptyState, FormActions, Notice, PageHeader, ReadOnlyNote, RowActions } from "@/components/ui";

const EMPTY_FORM = { id: null, date: "", durationMinutes: "", roomId: "" };

export default function RehearsalsPage() {
    const { group, isLeader } = useGroup();
    const rehearsals = useGroupResource("rehearsals");
    const rooms = useGroupResource("rooms");
    const [form, setForm] = useState(EMPTY_FORM);
    const editing = form.id !== null;

    const field = (name) => (event) => setForm({ ...form, [name]: event.target.value });

    const today = todayIso();
    const sorted = [...rehearsals.items].sort((a, b) => a.date.localeCompare(b.date));

    async function handleSubmit(event) {
        event.preventDefault();
        const saved = await rehearsals.save({
            id: form.id,
            date: form.date,
            durationMinutes: toNumberOrNull(form.durationMinutes),
            roomId: Number(form.roomId),
        });
        if (saved) setForm(EMPTY_FORM);
    }

    function startEditing(rehearsal) {
        setForm({
            id: rehearsal.id,
            date: rehearsal.date ?? "",
            durationMinutes: rehearsal.durationMinutes ?? "",
            roomId: String(rehearsal.room?.id ?? ""),
        });
    }

    async function handleDelete(rehearsal) {
        const name = `the rehearsal on ${formatDate(rehearsal.date)}`;
        if (!window.confirm(`Delete ${name}?`)) return;
        if (await rehearsals.remove(rehearsal.id) && form.id === rehearsal.id) setForm(EMPTY_FORM);
    }

    const loadError = rehearsals.error ?? rooms.error;

    return (
        <>
            <PageHeader title="Rehearsals" note={countLabel(rehearsals.items.length, "rehearsal")} />
            <Notice
                message={loadError}
                onDismiss={() => { rehearsals.setError(null); rooms.setError(null); }}
            />

            {isLeader ? (
                <form className="editor" onSubmit={handleSubmit}>
                    <h2>{editing ? "Edit rehearsal" : "Schedule a rehearsal"}</h2>
                    <div className="fields">
                        <label>
                            Date
                            <input type="date" required value={form.date} onChange={field("date")} />
                        </label>
                        <label>
                            Length (minutes)
                            <input
                                type="number"
                                required
                                min="15"
                                max="720"
                                step="15"
                                value={form.durationMinutes}
                                onChange={field("durationMinutes")}
                            />
                        </label>
                        <label>
                            Room
                            <select required value={form.roomId} onChange={field("roomId")}>
                                <option value="">Choose a room</option>
                                {rooms.items.map((room) => (
                                    <option key={room.id} value={room.id}>{room.name}</option>
                                ))}
                            </select>
                            {!rooms.loading && rooms.items.length === 0 && (
                                <span className="field-help">
                                    <Link href={`/groups/${group.id}/rooms`}>Add a room</Link> first.
                                </span>
                            )}
                        </label>
                    </div>
                    <FormActions editing={editing} addLabel="Schedule rehearsal" onCancel={() => setForm(EMPTY_FORM)} />
                </form>
            ) : (
                <ReadOnlyNote />
            )}

            <div className="table-wrap">
                <table className="data">
                    <thead>
                        <tr>
                            <th scope="col">Date</th>
                            <th scope="col">Room</th>
                            <th scope="col" className="num">Length</th>
                            {isLeader && <th scope="col"><span className="sr-only">Actions</span></th>}
                        </tr>
                    </thead>
                    <tbody>
                        {sorted.map((rehearsal) => {
                            const past = rehearsal.date < today;
                            const classes = [past && "is-past", form.id === rehearsal.id && "is-editing"]
                                .filter(Boolean).join(" ");
                            return (
                                <tr key={rehearsal.id} className={classes || undefined}>
                                    <td className="nowrap">
                                        {formatDate(rehearsal.date)}
                                        {past && <span className="sub scrawl">Past</span>}
                                    </td>
                                    <td className="lead-cell">{rehearsal.room?.name}</td>
                                    <td className="num nowrap">{formatDuration(rehearsal.durationMinutes)}</td>
                                    {isLeader && (
                                        <RowActions
                                            label={`rehearsal on ${formatDate(rehearsal.date)}`}
                                            onEdit={() => startEditing(rehearsal)}
                                            onDelete={() => handleDelete(rehearsal)}
                                        />
                                    )}
                                </tr>
                            );
                        })}
                    </tbody>
                </table>
            </div>
            {!rehearsals.loading && rehearsals.items.length === 0 && (
                <EmptyState leaderHint="Schedule the first one with the form above.">No rehearsals yet.</EmptyState>
            )}
        </>
    );
}
