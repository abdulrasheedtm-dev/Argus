import {decodeToken, getSession, setSession} from '../auth/tokenStore';

export const API_URL = (import.meta.env.VITE_API_URL ?? 'http://localhost:8080').replace(/\/$/, '');
export const WS_URL: string =
    import.meta.env.VITE_WS_URL ?? `${API_URL.replace(/^http/, 'ws')}/ws`;

export class ApiError extends Error {
    status: number;

    constructor(status: number, message: string) {
        super(message);
        this.name = 'ApiError';
        this.status = status;
    }
}

export const errMsg = (e: unknown) => (e instanceof Error ? e.message : String(e));

let refreshing: Promise<boolean> | null = null;

function refresh(): Promise<boolean> {
    if (refreshing) return refreshing;
    const s = getSession();
    if (!s) return Promise.resolve(false);
    refreshing = (async () => {
        try {
            const res = await fetch(`${API_URL}/api/auth/v1/refresh`, {
                method: 'POST',
                headers: {'Content-Type': 'application/json'},
                body: JSON.stringify({refreshToken: s.refreshToken}),
            });
            if (!res.ok) return false;
            const data = (await res.json()) as { accessToken: string };
            const current = getSession();
            if (!current) return false;
            setSession({...current, accessToken: data.accessToken});
            return true;
        } catch {
            return false;
        } finally {
            refreshing = null;
        }
    })();
    return refreshing;
}

export async function ensureFreshToken(): Promise<string | null> {
    const s = getSession();
    if (!s) return null;
    const claims = decodeToken(s.accessToken);
    if (claims && claims.exp * 1000 - Date.now() < 20_000) {
        if (!(await refresh())) {
            setSession(null);
            return null;
        }
    }
    return getSession()?.accessToken ?? null;
}

interface Options {
    method?: string;
    body?: unknown;
    query?: Record<string, string | number | undefined>;
    auth?: boolean;
}

export async function api<T>(path: string, o: Options = {}): Promise<T> {
    const url = new URL(API_URL + path);
    for (const [k, v] of Object.entries(o.query ?? {})) {
        if (v !== undefined) url.searchParams.set(k, String(v));
    }
    const send = () => {
        const headers: Record<string, string> = {};
        if (o.body !== undefined) headers['Content-Type'] = 'application/json';
        const s = getSession();
        if (o.auth !== false && s) headers.Authorization = `Bearer ${s.accessToken}`;
        return fetch(url, {
            method: o.method ?? 'GET',
            headers,
            body: o.body !== undefined ? JSON.stringify(o.body) : undefined,
        });
    };

    let res: Response;
    try {
        res = await send();
    } catch {
        throw new ApiError(0, `Cannot reach the Argus backend at ${API_URL}. Is it running?`);
    }
    if (res.status === 401 && o.auth !== false) {
        if (await refresh()) res = await send();
        else setSession(null);
    }
    if (!res.ok) {
        let message = `Request failed (${res.status})`;
        try {
            const j = (await res.json()) as { message?: string };
            if (j?.message) message = j.message;
        } catch {
            /* body was not JSON */
        }
        throw new ApiError(res.status, message);
    }
    if (res.status === 204) return undefined as T;
    const text = await res.text();
    return (text ? JSON.parse(text) : undefined) as T;
}
