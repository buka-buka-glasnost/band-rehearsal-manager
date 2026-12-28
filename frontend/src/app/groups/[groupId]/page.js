"use client";

import { useRouter } from "next/navigation";
import { useEffect } from "react";
import { useGroup } from "@/lib/group";

export default function GroupPage() {
    const { group } = useGroup();
    const router = useRouter();

    useEffect(() => {
        router.replace(`/groups/${group.id}/rehearsals`);
    }, [group.id, router]);

    return null;
}
