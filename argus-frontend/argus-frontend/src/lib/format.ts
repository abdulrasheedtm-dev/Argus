export function parseUtc(s: string | null | undefined): number {
    if (!s) return NaN;
    const trimmed = s.replace(/(\.\d{3})\d+/, '$1');
    const withZone = /(Z|[+-]\d\d:?\d\d)$/.test(trimmed) ? trimmed : `${trimmed}Z`;
    return Date.parse(withZone);
}

export const fmtTime = (ms: number) =>
    Number.isFinite(ms) ? new Date(ms).toLocaleTimeString('en-GB', {hour12: false}) : '—';

export const fmtDateTime = (ms: number) =>
    Number.isFinite(ms)
        ? new Date(ms).toLocaleString('en-GB', {hour12: false, dateStyle: 'medium', timeStyle: 'short'})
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
        : `₹${n.toLocaleString('en-IN', {maximumFractionDigits: 2})}`;

export const acct = (id: string | null | undefined) => (id ? `#${id}` : '—');
