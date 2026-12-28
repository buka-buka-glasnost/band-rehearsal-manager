"use client";

import { useGroup } from "@/lib/group";

// A headline printed in two inks, slightly out of register. The text is repeated in
// data-text so CSS can print the pink pass; screen readers only read it once.
export function RisoHeading({ as: Tag = "h1", children, className = "", ...props }) {
    return (
        <Tag className={`riso ${className}`.trim()} data-text={children} {...props}>
            {children}
        </Tag>
    );
}

// Page title with an optional marker note next to it, e.g. "6 rehearsals"
export function PageHeader({ title, note }) {
    return (
        <div className="page-header">
            <RisoHeading>{title}</RisoHeading>
            {note && <p className="scrawl">{note}</p>}
        </div>
    );
}

export function Notice({ message, onDismiss }) {
    if (!message) return null;
    return (
        <div className="notice" role="alert">
            <p>{message}</p>
            {onDismiss && (
                <button type="button" className="button small" onClick={onDismiss}>
                    Dismiss
                </button>
            )}
        </div>
    );
}

// Shown instead of the form to users who are not leaders
export function ReadOnlyNote() {
    return <p className="read-only">You can view this list. Only a leader of the group can make changes.</p>;
}

// Shown for an empty list: leaders get a pointer to the form, others a plain statement
export function EmptyState({ children, leaderHint }) {
    const { isLeader } = useGroup();
    return (
        <p className="empty">
            {children}
            {isLeader && leaderHint ? ` ${leaderHint}` : ""}
        </p>
    );
}

export function RowActions({ label, onEdit, onDelete, deleteLabel = "Delete" }) {
    return (
        <td className="row-actions">
            <button type="button" className="button link" onClick={onEdit} aria-label={`Edit ${label}`}>
                Edit
            </button>
            <button type="button" className="button link danger" onClick={onDelete} aria-label={`${deleteLabel} ${label}`}>
                {deleteLabel}
            </button>
        </td>
    );
}

export function FormActions({ editing, addLabel, onCancel }) {
    return (
        <div className="form-actions">
            <button type="submit" className="button primary">
                {editing ? "Save changes" : addLabel}
            </button>
            {editing && (
                <button type="button" className="button" onClick={onCancel}>
                    Cancel
                </button>
            )}
        </div>
    );
}
