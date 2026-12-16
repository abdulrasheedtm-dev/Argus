import { useState, type FormEvent } from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { errMsg } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { EyeGlyph } from '../components/Iris';
import { ErrorNote } from '../components/ui';

export function Login() {
  const { user, login } = useAuth();
  const location = useLocation();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  if (user) {
    const from = (location.state as { from?: string } | null)?.from ?? '/';
    return <Navigate to={from} replace />;
  }

  async function submit(e: FormEvent) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await login(email, password);
    } catch (err) {
      setError(errMsg(err));
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="login">
      <div className="login-art" aria-hidden="true">
        <EyeGlyph size={120} />
      </div>
      <form className="login-form" onSubmit={(e) => void submit(e)}>
        <div className="eb">Argus · payment risk console</div>
        <h1 className="h">
          Never <i>sleeps.</i>
        </h1>
        <div>
          <label htmlFor="email">Email</label>
          <input id="email" className="in" type="email" autoComplete="username" required value={email} onChange={(e) => setEmail(e.target.value)} />
        </div>
        <div>
          <label htmlFor="password">Password</label>
          <div style={{ position: 'relative' }}>
            <input
              id="password"
              className="in"
              style={{ paddingRight: 84 }}
              type={showPassword ? 'text' : 'password'}
              autoComplete="current-password"
              required
              value={password}
              onChange={(e) => setPassword(e.target.value)}
            />
            <button
              type="button"
              className="xs"
              aria-pressed={showPassword}
              aria-label={showPassword ? 'Hide password' : 'Show password'}
              onClick={() => setShowPassword((v) => !v)}
              style={{
                position: 'absolute', right: 0, top: 0, height: '100%', minWidth: 76,
                background: 'transparent', border: 0, color: '#B7ABFF', cursor: 'pointer',
                letterSpacing: '.14em', fontFamily: 'inherit',
              }}
            >
              {showPassword ? 'HIDE' : 'SHOW'}
            </button>
          </div>
        </div>
        <ErrorNote message={error} />
        <button className="btn p" type="submit" disabled={busy}>
          {busy ? 'Signing in…' : 'Sign in →'}
        </button>
      </form>
    </div>
  );
}
