"use client";

import { useState } from "react";
import InvitePanel from "@/components/InvitePanel";
import { EmptyState, FormActions, Notice, PageHeader, ReadOnlyNote, RowActions } from "@/components/ui";
import api from "@/lib/api";
import { countLabel } from "@/lib/format";
import { useGroup } from "@/lib/group";
import { useGroupResource } from "@/lib/useResource";

const EMPTY_FORM = { id: null, name: "", instrument: "" };

export default function MembersPage() {
    const { group, isLeader, reload: reloadGroups } = useGroup();
    const members = useGroupResource("members");
    const [form, setForm] = useState(EMPTY_FORM);
    // Changes when the server turned the invite link off, so the panel loads again
    const [inviteVersion, setInviteVersion] = useState(0);
    const edited = members.items.find((member) => member.id === form.id);
    const active = members.items.filter((member) => member.active);

    const field = (name) => (event) => setForm({ ...form, [name]: event.target.value });

    async function handleSubmit(event) {
        event.preventDefault();
        const saved = await members.save({ id: form.id, name: form.name.trim(), instrument: form.instrument.trim() });
        if (saved) setForm(EMPTY_FORM);
    }

    // Changes that go beyond the form: rights, account, former members
    async function act(member, question, request) {
        if (question && !window.confirm(question)) return;
        if (!await members.run(request)) return;
        setForm(EMPTY_FORM);
        // The leader may have changed their own rights
        if (member.id === group.myMemberId) await reloadGroups();
    }

    const url = (member) => `/groups/${group.id}/members/${member.id}`;

    const setRole = (member, role) => act(member,
        role === "LEADER"
            ? `Make ${member.name} a leader? They will be able to change everything in the group.`
            : `Remove leader rights from ${member.name}?`,
        () => api.put(`${url(member)}/role`, { role }));

    const unlink = (member) => act(member,
        `Unlink the account from ${member.name}? That person loses access, but the name and attendance stay. `
            + "While the invite link is on, they can use it to choose a name again.",
        () => api.post(`${url(member)}/unlink`));

    const remove = (member) => act(member,
        `Remove ${member.name} from the group? Their attendance history is kept.${
            member.hasAccount ? " The invite link is turned off, so they cannot come back with it." : ""}`,
        async () => {
            await api.delete(url(member));
            setInviteVersion((version) => version + 1);
        });

    const restore = (member) => act(member, null, () => api.post(`${url(member)}/restore`));

    return (
        <>
            <PageHeader title="Members" note={countLabel(active.length, "member")} />
            <Notice message={members.error} onDismiss={() => members.setError(null)} />

            {isLeader && <InvitePanel key={inviteVersion} />}

            {isLeader ? (
                <form className="editor" onSubmit={handleSubmit}>
                    <h2>{edited ? `Edit ${edited.name}` : "Add someone without an account"}</h2>
                    <div className="fields">
                        <label>
                            Name
                            <input required maxLength={255} value={form.name} onChange={field("name")} />
                        </label>
                        <label>
                            Instrument or part (optional)
                            <input maxLength={255} value={form.instrument} onChange={field("instrument")} />
                        </label>
                    </div>
                    <FormActions editing={Boolean(edited)} addLabel="Add member" onCancel={() => setForm(EMPTY_FORM)} />
                    {edited?.hasAccount && (
                        <div className="form-actions">
                            {edited.role === "LEADER" ? (
                                <button type="button" className="button small" onClick={() => setRole(edited, "MEMBER")}>
                                    Remove leader rights
                                </button>
                            ) : (
                                <button type="button" className="button small" onClick={() => setRole(edited, "LEADER")}>
                                    Make leader
                                </button>
                            )}
                            <button type="button" className="button small danger" onClick={() => unlink(edited)}>
                                Unlink account
                            </button>
                        </div>
                    )}
                </form>
            ) : (
                <ReadOnlyNote />
            )}

            <div className="table-wrap">
                <table className="data">
                    <thead>
                        <tr>
                            <th scope="col">Name</th>
                            <th scope="col">Instrument or part</th>
                            <th scope="col">Status</th>
                            {isLeader && <th scope="col"><span className="sr-only">Actions</span></th>}
                        </tr>
                    </thead>
                    <tbody>
                        {members.items.map((member) => {
                            const classes = [!member.active && "is-past", form.id === member.id && "is-editing"]
                                .filter(Boolean).join(" ");
                            return (
                                <tr key={member.id} className={classes || undefined}>
                                    <td className="lead-cell">
                                        {member.name}{member.id === group.myMemberId && " (you)"}
                                    </td>
                                    <td>{member.instrument}</td>
                                    <td>{memberStatus(member)}</td>
                                    {isLeader && (member.active ? (
                                        <RowActions
                                            label={member.name}
                                            deleteLabel="Remove"
                                            onEdit={() => setForm({
                                                id: member.id, name: member.name, instrument: member.instrument ?? "",
                                            })}
                                            onDelete={() => remove(member)}
                                        />
                                    ) : (
                                        <td className="row-actions">
                                            <button
                                                type="button"
                                                className="button link"
                                                aria-label={`Restore ${member.name}`}
                                                onClick={() => restore(member)}
                                            >
                                                Restore
                                            </button>
                                        </td>
                                    ))}
                                </tr>
                            );
                        })}
                    </tbody>
                </table>
            </div>
            {!members.loading && members.items.length === 0 && <EmptyState>No members yet.</EmptyState>}
        </>
    );
}

function memberStatus(member) {
    if (!member.active) return "Former";
    if (!member.hasAccount) return <span className="muted">No account</span>;
    return member.role === "LEADER" ? "Leader" : "Member";
}
