// The sections of one group, in the order they appear in the navigation
export function groupSections(groupId) {
    return [
        { href: `/groups/${groupId}/rehearsals`, label: "Rehearsals" },
        { href: `/groups/${groupId}/members`, label: "Members" },
        { href: `/groups/${groupId}/rooms`, label: "Rooms" },
        { href: `/groups/${groupId}/attendance`, label: "Attendance" },
        { href: `/groups/${groupId}/settings`, label: "Settings" },
    ];
}
