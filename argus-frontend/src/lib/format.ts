export function parseUtc(s: string | null | undefined): number {
    if (!s) return NaN;
    const trimmed = s.replace(/(\.\d{3})\d+/, '$1');
    const withZone = /(Z|[+-]\d\d:?\d\d)$/.test(trimmed) ? trimmed : `${trimmed}Z`;
    return Date.parse(withZone);
}

export const fmtTime = (ms: number) =>
    Number.isFinite(ms) ? new Date(ms).toLocaleTimeString('en-GB', { hour12: false }) : '—';

export const fmtDateTime = (ms: number) =>
    Number.isFinite(ms)
        ? new Date(ms).toLocaleString('en-GB', { hour12: false, dateStyle: 'medium', timeStyle: 'short' })
        : '—';

export const fmtPct = (v: number | null | undefined, digits = 1) =>
    v === null || v === undefined ? 'n/a' : `${(v * 100).toFixed(digits)}%`;

export const shortId = (id: string) => (id.length > 14 ? `${id.slice(0, 8)}…${id.slice(-4)}` : id);

export const pretty = (code: string) =>
    code.toLowerCase().split('_').map((w) => w.charAt(0).toUpperCase() + w.slice(1)).join(' ');

export function compact(value: unknown): string {
    if (value === null || value === undefined) return '—';
    if (typeof value === 'object') return JSON.stringify(value);
    return String(value);
}

export const fmtMoney = (n: number | null | undefined) =>
    n === null || n === undefined || !Number.isFinite(n)
        ? '—'
        : `₹${n.toLocaleString('en-IN', { maximumFractionDigits: 2 })}`;

export function ordinal(n: number): string {
    const v = Math.abs(n) % 100;
    const suffix = v >= 11 && v <= 13 ? 'th' : ({ 1: 'st', 2: 'nd', 3: 'rd' } as Record<number, string>)[Math.abs(n) % 10] ?? 'th';
    return `${n}${suffix}`;
}

export function fmtAgo(ms: number): string {
    const s = Math.max(0, Math.round(ms / 1000));
    if (s < 60) return `${s}s ago`;
    if (s < 3600) return `${Math.floor(s / 60)} min ago`;
    return `${Math.floor(s / 3600)} h ${Math.floor((s % 3600) / 60)} min ago`;
}

export const acct = (id: string | null | undefined) => (id ? `#${id}` : '—');