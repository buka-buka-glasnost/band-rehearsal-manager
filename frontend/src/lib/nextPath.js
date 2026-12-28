// Where to go after logging in, carried as ?next=/some/path

const PUBLIC_PATHS = ["/login", "/register"];

export function isPublicPath(pathname) {
    return PUBLIC_PATHS.includes(pathname);
}

// Anyone can write a link with ?next=..., so accept only a path inside this app.
// Parsing it like the browser does also catches "//evil.com" and "/\evil.com". The parsed path is
// checked again, because "/.//evil.com" turns into "//evil.com" only once the dots are resolved.
export function safeNextPath(value, origin) {
    if (!value?.startsWith("/")) return "/";
    try {
        const url = new URL(value, origin);
        if (url.origin !== origin || url.pathname.startsWith("//") || isPublicPath(url.pathname)) return "/";
        return url.pathname + url.search + url.hash;
    } catch {
        return "/";
    }
}

export function nextQuery(path) {
    return !path || path === "/" ? "" : `?next=${encodeURIComponent(path)}`;
}
