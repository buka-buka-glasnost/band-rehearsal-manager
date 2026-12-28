"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect } from "react";
import { useAuth } from "@/lib/auth";
import { GroupProvider, useGroup } from "@/lib/group";
import { isPublicPath, nextQuery, safeNextPath } from "@/lib/nextPath";
import { groupSections } from "@/lib/sections";

// Wraps every page: sends logged-out visitors to /login (and back afterwards), and shows
// the masthead with the open group and the current user once someone is logged in.
export default function AppShell({ children }) {
    const { user, ready } = useAuth();
    const pathname = usePathname();
    const router = useRouter();
    const isPublic = isPublicPath(pathname);

    useEffect(() => {
        if (!ready) return;
        if (!user && !isPublic) router.replace(`/login${nextQuery(pathname)}`);
        if (user && isPublic) {
            const next = new URLSearchParams(window.location.search).get("next");
            router.replace(safeNextPath(next, window.location.origin));
        }
    }, [ready, user, isPublic, pathname, router]);

    if (!ready) return null;

    if (isPublic) {
        return user ? null : <main className="auth-page">{children}</main>;
    }
    if (!user) return null;

    return (
        <GroupProvider key={user.username}>
            <Masthead />
            <main className="page">{children}</main>
        </GroupProvider>
    );
}

function Masthead() {
    const { user, logout } = useAuth();
    const { groups, group, isLeader } = useGroup();
    const pathname = usePathname();
    const router = useRouter();

    async function handleLogout() {
        await logout();
        router.replace("/login");
    }

    return (
        <header className="masthead">
            <div className="masthead-row">
                <Link href="/" className="brand">Band Rehearsal Manager</Link>
                <div className="account">
                    <span className="account-name">{user.username}</span>
                    <button type="button" className="button small" onClick={handleLogout}>
                        Log out
                    </button>
                </div>
            </div>

            {group && (
                <>
                    <div className="group-bar">
                        {groups.length > 1 ? (
                            <select
                                aria-label="Open group"
                                className="group-switch"
                                value={group.id}
                                onChange={(event) => router.push(`/groups/${event.target.value}/rehearsals`)}
                            >
                                {groups.map((option) => (
                                    <option key={option.id} value={option.id}>{option.name}</option>
                                ))}
                            </select>
                        ) : (
                            <strong className="group-name">{group.name}</strong>
                        )}
                        <span className="sticker" data-role={group.myRole}>{isLeader ? "Leader" : "Member"}</span>
                    </div>
                    <nav className="sections" aria-label="Sections">
                        {groupSections(group.id).map((section) => (
                            <Link
                                key={section.href}
                                href={section.href}
                                aria-current={pathname === section.href ? "page" : undefined}
                            >
                                {section.label}
                            </Link>
                        ))}
                    </nav>
                </>
            )}
        </header>
    );
}
