import { useState, type FormEvent } from 'react';
import { errMsg } from '../api/client';
import { Users as UsersApi } from '../api/endpoints';
import type { CreatableRole } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { ErrorNote, Hero, Pill } from '../components/ui';

const ROLES: { value: CreatableRole; label: string; can: string }[] = [
  { value: 'ANALYST', label: 'Analyst', can: 'Triages alerts, works cases, runs the simulator and evaluations.' },
  { value: 'RULE_MANAGER', label: 'Rule manager', can: 'Edits and enables rules. Can read alerts, cases and evaluations.' },
];

const checks = (pw: string) => [
  { ok: pw.length >= 8, text: 'At least 8 characters' },
  { ok: /[a-z]/.test(pw), text: 'A lowercase letter' },
  { ok: /[A-Z]/.test(pw), text: 'An uppercase letter' },
  { ok: /\d/.test(pw), text: 'A digit' },
  { ok: /[^A-Za-z0-9]/.test(pw), text: 'A special character' },
  { ok: new TextEncoder().encode(pw).length <= 72, text: 'At most 72 bytes' },
];

export function Users() {
  const { user } = useAuth();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [show, setShow] = useState(false);
  const [role, setRole] = useState<CreatableRole>('ANALYST');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [formKey, setFormKey] = useState(0);
  const [created, setCreated] = useState<{ email: string; role: CreatableRole }[]>([]);

  const rules = checks(password);
  const valid = rules.every((r) => r.ok) && email.includes('@');

  async function submit(e: FormEvent) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await UsersApi.create(email.trim(), password, role);
      setCreated((c) => [{ email: email.trim().toLowerCase(), role }, ...c]);
      setEmail('');
      setPassword('');
      setShow(false);
      setFormKey((k) => k + 1);
    } catch (err) {
      setError(errMsg(err));
    } finally {
      setBusy(false);
    }
  }

  if (user?.role !== 'ADMIN') {
    return (
      <>
        <Hero eyebrow="Users · administration">Admins <i>only.</i></Hero>
        <div className="note">Creating users needs the ADMIN role. You are signed in as {user?.role}.</div>
      </>
    );
  }

  return (
    <>
      <Hero eyebrow="Users · administration" sub="New users can sign in straight away. The backend does not create admins here.">
        Add a <i>teammate.</i>
      </Hero>
      <div className="row">
        <form key={formKey} className="g col" style={{ flex: '1 1 420px', maxWidth: 520 }} onSubmit={(e) => void submit(e)} autoComplete="off">
          <div className="field"><label htmlFor="ue">Email</label><input id="ue" name="new-user-email" className="in" type="email" required autoComplete="off" value={email} onChange={(e) => setEmail(e.target.value)} /></div>
          <div className="field">
            <label htmlFor="up">Password</label>
            <div className="pwrap">
              <input id="up" name="new-user-password" className="in" type={show ? 'text' : 'password'} required autoComplete="new-password" value={password} onChange={(e) => setPassword(e.target.value)} />
              <button type="button" aria-pressed={show} aria-label={show ? 'Hide password' : 'Show password'} onClick={() => setShow((s) => !s)}>{show ? 'HIDE' : 'SHOW'}</button>
            </div>
          </div>
          <ul style={{ listStyle: 'none', margin: 0, padding: 0, display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 4 }} className="xs">
            {rules.map((r) => <li key={r.text} className={r.ok ? 'ok-dot' : 'mu'}>{r.ok ? '●' : '○'} {r.text}</li>)}
          </ul>
          <div className="field">
            <label htmlFor="ur">Role</label>
            <select id="ur" className="in" value={role} onChange={(e) => setRole(e.target.value as CreatableRole)}>
              {ROLES.map((r) => <option key={r.value} value={r.value}>{r.label}</option>)}
            </select>
            <span className="xs mu">{ROLES.find((r) => r.value === role)?.can}</span>
          </div>
          <ErrorNote message={error} />
          <button className="btn p" type="submit" disabled={busy || !valid}>{busy ? 'Creating…' : 'Create user →'}</button>
        </form>

        <div className="g" style={{ flex: '1 1 320px' }}>
          <div className="eb" style={{ marginBottom: 8 }}>Created in this session</div>
          <div className="list">
            {created.length === 0 && <div className="empty">Nobody yet. The backend has no endpoint that lists users, so only accounts you add here are shown.</div>}
            {created.map((c) => (
              <div className="item" style={{ cursor: 'default' }} key={c.email}>
                <b className="grow">{c.email}</b>
                <Pill tone={c.role === 'ANALYST' ? 'shd' : 'rev'}>{c.role}</Pill>
              </div>
            ))}
          </div>
        </div>
      </div>
    </>
  );
}
