"use client";

import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { Notice, RisoHeading } from "@/components/ui";
import api, { errorMessage } from "@/lib/api";
import { useAuth } from "@/lib/auth";
import { useGroup } from "@/lib/group";

const SOMEONE_NEW = "new";

export default function JoinPage() {
    const { token } = useParams();
    const { user } = useAuth();
    const { reload } = useGroup();
    const router = useRouter();
    const url = `/invites/${encodeURIComponent(token)}`;

    const [invite, setInvite] = useState(null);
    const [loadError, setLoadError] = useState(null);
    const [error, setError] = useState(null);
    // The id of an existing member, SOMEONE_NEW, or "" until something is chosen
    const [choice, setChoice] = useState("");
    const [name, setName] = useState(user.username);
    const [instrument, setInstrument] = useState("");
    const [submitting, setSubmitting] = useState(false);

    async function load() {
        try {
            const { data } = await api.get(url);
            if (data.alreadyMember) {
                router.replace(`/groups/${data.groupId}/rehearsals`);
                return;
            }
            setInvite(data);
            setChoice(data.unclaimed.length === 0 ? SOMEONE_NEW : "");
        } catch (e) {
            setInvite(null);
            setLoadError(errorMessage(e));
        }
    }

    useEffect(() => {
        load();
        // eslint-disable-next-line react-hooks/exhaustive-deps -- load only depends on the address
    }, [url]);

    async function handleSubmit(event) {
        event.preventDefault();
        setError(null);
        setSubmitting(true);
        try {
            const body = choice === SOMEONE_NEW
                ? { name: name.trim(), instrument: instrument.trim() }
                : { memberId: Number(choice) };
            const { data } = await api.post(`${url}/join`, body);
            await reload();
            router.replace(`/groups/${data.id}/rehearsals`);
        } catch (e) {
            setError(errorMessage(e));
            setSubmitting(false);
            // The name may have been taken, or the link turned off, in the meantime
            await load();
        }
    }

    if (loadError) {
        return (
            <section className="flyer">
                <RisoHeading>Can&apos;t join</RisoHeading>
                <p className="flyer-where">
                    {loadError}{!/[.!?]$/.test(loadError) && "."} Ask the leader of the group for a new link.
                    {" "}<Link href="/">Go to your groups</Link>
                </p>
            </section>
        );
    }
    if (!invite) return null;

    return (
        <>
            <section className="flyer">
                <p className="scrawl">You&apos;re invited</p>
                <RisoHeading>{invite.groupName}</RisoHeading>
            </section>
            <Notice message={error} onDismiss={() => setError(null)} />
            <form className="editor join" onSubmit={handleSubmit}>
                <h2>Who are you?</h2>
                {invite.unclaimed.length > 0 && (
                    <div className="join-names" role="radiogroup" aria-label="Your name">
                        {invite.unclaimed.map((member) => (
                            <label key={member.id} className="choice">
                                <input type="radio" name="who" required value={member.id}
                                    checked={choice === String(member.id)}
                                    onChange={(event) => setChoice(event.target.value)} />
                                <span>{member.name}{member.instrument && <span className="muted">, {member.instrument}</span>}</span>
                            </label>
                        ))}
                        <label className="choice">
                            <input type="radio" name="who" required value={SOMEONE_NEW}
                                checked={choice === SOMEONE_NEW}
                                onChange={(event) => setChoice(event.target.value)} />
                            I&apos;m not on the list
                        </label>
                    </div>
                )}
                {choice === SOMEONE_NEW && (
                    <div className="fields">
                        <label>
                            Your name
                            <input required maxLength={255} value={name} onChange={(event) => setName(event.target.value)} />
                        </label>
                        <label>
                            Instrument or part (optional)
                            <input maxLength={255} value={instrument} onChange={(event) => setInstrument(event.target.value)} />
                        </label>
                    </div>
                )}
                <div className="form-actions">
                    <button type="submit" className="button primary" disabled={submitting}>
                        {submitting ? "Joining…" : "Join the group"}
                    </button>
                </div>
            </form>
        </>
    );
}
