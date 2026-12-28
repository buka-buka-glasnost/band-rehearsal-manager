// "2026-05-15" -> "Fri, 15 May 2026". The date is built in local time so it never shifts a day.
export function formatDate(isoDate) {
    if (!isoDate) return "";
    const [year, month, day] = isoDate.split("-").map(Number);
    return new Intl.DateTimeFormat("en-GB", {
        weekday: "short",
        day: "numeric",
        month: "short",
        year: "numeric",
    }).format(new Date(year, month - 1, day));
}

// "2026-10-20" -> "Tuesday 20 October", with the year only when it is not this year
export function formatDateLong(isoDate) {
    if (!isoDate) return "";
    const [year, month, day] = isoDate.split("-").map(Number);
    const options = { weekday: "long", day: "numeric", month: "long" };
    if (year !== new Date().getFullYear()) options.year = "numeric";
    return new Intl.DateTimeFormat("en-GB", options).format(new Date(year, month - 1, day));
}

// 150 -> "2 h 30 min"
export function formatDuration(minutes) {
    if (minutes == null) return "";
    const hours = Math.floor(minutes / 60);
    const rest = minutes % 60;
    if (hours === 0) return `${rest} min`;
    return rest === 0 ? `${hours} h` : `${hours} h ${rest} min`;
}

// "2027-01-04T15:20:00Z" -> "4 January 2027 at 16:20", in the user's time zone
export function formatInstant(instant) {
    return new Intl.DateTimeFormat("en-GB", { dateStyle: "long", timeStyle: "short" }).format(new Date(instant));
}

// Today's date as "YYYY-MM-DD" in local time, comparable with the dates from the API
export function todayIso() {
    const now = new Date();
    const pad = (n) => String(n).padStart(2, "0");
    return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
}

// Form inputs give strings; the API expects numbers or null
export function toNumberOrNull(value) {
    return value === "" || value == null ? null : Number(value);
}

// countLabel(1, "room") -> "1 room", countLabel(3, "room") -> "3 rooms"
export function countLabel(count, singular, plural = `${singular}s`) {
    return `${count} ${count === 1 ? singular : plural}`;
}
