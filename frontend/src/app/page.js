"use client";

import Link from "next/link";
import { Notice, RisoHeading } from "@/components/ui";
import { formatDate, formatDateLong, formatDuration, todayIso } from "@/lib/format";
import { GROUP_TYPES, useGroup } from "@/lib/group";
import { useResource } from "@/lib/useResource";

export default function HomePage() {
    const { groups, loading, error } = useGroup();
    const upcoming = useResource(`/my/upcoming-rehearsals?from=${todayIso()}`);

    if (loading || upcoming.loading) return null;
    if (error) return <Notice message={error} />;
    if (groups.length === 0) return <FirstGroup />;

    const [next, ...later] = upcoming.items;

    return (
        <>
            <Notice message={upcoming.error} onDismiss={() => upcoming.setError(null)} />

            {next ? (
                // The next rehearsal, set like a gig flyer
                <section className="flyer" aria-labelledby="next-group">
                    <p className="scrawl">Next up</p>
                    <RisoHeading id="next-group">{next.groupName}</RisoHeading>
                    <p className="flyer-when">{formatDateLong(next.date)}</p>
                    <p className="flyer-where">
                        {next.room && <><strong>{next.room.name}</strong>, {next.room.address}. </>}
                        Booked for {formatDuration(next.durationMinutes)}.
                    </p>
                </section>
            ) : (
                <section className="flyer">
                    <RisoHeading>Nothing booked</RisoHeading>
                    <p className="flyer-where">None of your groups has a rehearsal scheduled from today on.</p>
                </section>
            )}

            {later.length > 0 && (
                <>
                    <h2 className="section-title">After that</h2>
                    <div className="table-wrap">
                        <table className="data">
                            <thead>
                                <tr>
                                    <th scope="col">Date</th>
                                    <th scope="col">Group</th>
                                    <th scope="col">Room</th>
                                    <th scope="col" className="num">Length</th>
                                </tr>
                            </thead>
                            <tbody>
                                {later.map((rehearsal) => (
                                    <tr key={rehearsal.id}>
                                        <td className="nowrap">{formatDate(rehearsal.date)}</td>
                                        <td className="lead-cell">{rehearsal.groupName}</td>
                                        <td>
                                            {rehearsal.room?.name}
                                            <span className="sub">{rehearsal.room?.address}</span>
                                        </td>
                                        <td className="num nowrap">{formatDuration(rehearsal.durationMinutes)}</td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                </>
            )}

            <h2 className="section-title">Your groups</h2>
            <ul className="group-list">
                {groups.map((group) => (
                    <li key={group.id}>
                        <Link href={`/groups/${group.id}/rehearsals`}>{group.name}</Link>
                        <span className="muted">
                            {GROUP_TYPES[group.type]}{group.myRole === "LEADER" && ", you lead it"}
                        </span>
                    </li>
                ))}
            </ul>
            <Link href="/groups/new" className="button">New group</Link>
        </>
    );
}

function FirstGroup() {
    return (
        <section className="flyer">
            <p className="scrawl">Welcome</p>
            <RisoHeading>Create your first group</RisoHeading>
            <p className="flyer-where">
                A band, folk ensemble, choir or orchestra. You will lead it and can invite the others with a link.
            </p>
            <p><Link href="/groups/new" className="button primary">Create a group</Link></p>
            <p className="flyer-where">Joining an existing group? Ask its leader for the invite link and open it here.</p>
        </section>
    );
}
