"use client";

import Link from "next/link";
import { Notice, RisoHeading } from "@/components/ui";
import { useGroup } from "@/lib/group";

// Every page of a group renders only while the user is a member of it
export default function GroupLayout({ children }) {
    const { group, loading, error, reload } = useGroup();

    if (loading) return null;
    if (group) return <div key={group.id}>{children}</div>;
    if (error) {
        return (
            <>
                <Notice message={error} />
                <button type="button" className="button" onClick={reload}>Try again</button>
            </>
        );
    }
    return (
        <section className="flyer">
            <RisoHeading>No access</RisoHeading>
            <p className="flyer-where">You don&apos;t have access to this group. <Link href="/">Go to your groups</Link></p>
        </section>
    );
}
