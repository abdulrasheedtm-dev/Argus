import type { UserRole } from '../api/types';

export interface Session { email: string; accessToken: string; refreshToken: string }
export interface User { id: number; email: string; role: UserRole }

const KEY = 'argus.session';
const listeners = new Set<() => void>();

function load(): Session | null {
  try {
    const raw = sessionStorage.getItem(KEY);
    return raw ? (JSON.parse(raw) as Session) : null;
  } catch {
    return null;
  }
}

let session: Session | null = load();

export const getSession = () => session;

export function setSession(next: Session | null) {
  session = next;
  try {
    if (next) sessionStorage.setItem(KEY, JSON.stringify(next));
    else sessionStorage.removeItem(KEY);
  } catch {
    /* storage unavailable: keep in memory only */
  }
  listeners.forEach((l) => l());
}

export function subscribe(listener: () => void) {
  listeners.add(listener);
  return () => {
    listeners.delete(listener);
  };
}

export interface TokenClaims { sub: string; role: UserRole; exp: number }

export function decodeToken(token: string): TokenClaims | null {
  try {
    const part = token.split('.')[1];
    if (!part) return null;
    const b64 = part.replace(/-/g, '+').replace(/_/g, '/');
    const padded = b64 + '='.repeat((4 - (b64.length % 4)) % 4);
    return JSON.parse(atob(padded)) as TokenClaims;
  } catch {
    return null;
  }
}

export function userFromSession(s: Session | null): User | null {
  if (!s) return null;
  const claims = decodeToken(s.accessToken);
  if (!claims) return null;
  const id = Number(claims.sub);
  if (!Number.isFinite(id)) return null;
  return { id, email: s.email, role: claims.role };
}
