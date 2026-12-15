import type { ReactNode } from 'react';

export function Pill({ tone, children }: { tone: string; children: ReactNode }) {
  return <span className={`pill ${tone}`}>{children}</span>;
}

export function ErrorNote({ message, onRetry }: { message: string | null; onRetry?: () => void }) {
  if (!message) return null;
  return (
    <div className="note err" role="alert">
      <span>{message}</span>
      {onRetry && (
        <button className="btn sm-btn" onClick={onRetry}>
          Retry
        </button>
      )}
    </div>
  );
}

export function Empty({ children }: { children: ReactNode }) {
  return <div className="empty">{children}</div>;
}

export function Hero({ eyebrow, children, sub }: { eyebrow: string; children: ReactNode; sub?: ReactNode }) {
  return (
    <div>
      <div className="eb">{eyebrow}</div>
      <h1 className="h">{children}</h1>
      {sub && <div className="sf mu sub">{sub}</div>}
    </div>
  );
}

export function Reg({ children }: { children: ReactNode }) {
  return (
    <div className="reg">
      <i />
      <b />
      {children}
    </div>
  );
}
