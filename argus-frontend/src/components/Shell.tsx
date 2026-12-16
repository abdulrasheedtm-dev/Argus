import { NavLink, Outlet, useLocation } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import { DecisionStreamProvider, useStream } from '../realtime/DecisionStream';
import { EyeGlyph } from './Iris';

const NAV: { to: string; roman: string; label: string; end: boolean; admin?: boolean }[] = [
  { to: '/', roman: 'I', label: 'Watch', end: true },
  { to: '/trace', roman: 'II', label: 'Trace', end: false },
  { to: '/cases', roman: 'III', label: 'Cases', end: false },
  { to: '/rules', roman: 'IV', label: 'Rules', end: false },
  { to: '/proof', roman: 'V', label: 'Proof', end: false },
  { to: '/simulate', roman: 'VI', label: 'Simulate', end: false },
  { to: '/users', roman: 'VII', label: 'Users', end: false, admin: true },
];

function StreamBadge() {
  const { status, streamError } = useStream();
  const base = status === 'live' ? '● STREAMING /topic/decisions' : status === 'connecting' ? '○ CONNECTING' : '○ OFFLINE · RETRYING';
  const text = status === 'offline' && streamError ? `${base} · ${streamError}` : base;
  return <span className={`xs live ${status}`} title={streamError ?? undefined}>{text}</span>;
}

function PinReminder() {
  const { events, pinnedId, setPinnedId } = useStream();
  const { pathname } = useLocation();
  if (pinnedId === null || pathname === '/' || !events.some((e) => e.decisionId === pinnedId)) return null;
  return (
    <button className="btn sm-btn" onClick={() => setPinnedId(null)} title="Release the pinned decision on Watch">
      ● Pinned #{pinnedId} · Release
    </button>
  );
}

function Frame() {
  const { user, logout } = useAuth();
  return (
    <div className="app">
      <header className="top">
        <div className="wm">
          <EyeGlyph />
          Argus<small>NEVER SLEEPS</small>
        </div>
        <nav className="nv" aria-label="Main">
          {NAV.filter((n) => !n.admin || user?.role === 'ADMIN').map((n) => (
            <NavLink key={n.to} to={n.to} end={n.end} className={({ isActive }) => (isActive ? 'on' : '')}>
              <b>{n.roman}</b>
              {n.label}
            </NavLink>
          ))}
        </nav>
        <div className="who">
          <PinReminder />
          <StreamBadge />
          <span className="xs mu">
            {user?.email} · {user?.role}
          </span>
          <button className="btn sm-btn" onClick={() => void logout()}>
            Sign out
          </button>
        </div>
      </header>
      <main className="page">
        <Outlet />
      </main>
    </div>
  );
}

export function Shell() {
  return (
    <DecisionStreamProvider>
      <Frame />
    </DecisionStreamProvider>
  );
}
