"use client";

import { GROUP_TYPES } from "@/lib/group";

// The fields shared by "create a group" and the group's settings
export default function GroupFields({ form, setForm, children }) {
    const field = (name) => (event) => setForm({ ...form, [name]: event.target.value });
    return (
        <div className="fields">
            <label>
                Group name
                <input required maxLength={255} value={form.name} onChange={field("name")} />
            </label>
            <label>
                Type
                <select required value={form.type} onChange={field("type")}>
                    {Object.entries(GROUP_TYPES).map(([value, label]) => (
                        <option key={value} value={value}>{label}</option>
                    ))}
                </select>
            </label>
            {children}
            <label>
                Genre (optional)
                <input maxLength={255} value={form.genre} onChange={field("genre")} />
            </label>
            <label>
                Founded (optional)
                <input type="number" min="1900" max="2100" value={form.foundedYear} onChange={field("foundedYear")} />
            </label>
        </div>
    );
}
