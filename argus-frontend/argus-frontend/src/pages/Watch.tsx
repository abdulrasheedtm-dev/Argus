import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { errMsg } from '../api/client';
import { Alerts, Decisions } from '../api/endpoints';
import type { AlertStatus } from '../api/types';
import { can, useAuth } from '../auth/AuthContext';
import { Iris } from '../components/Iris';
import { Radar } from '../components/Radar';
import { Empty, ErrorNote, Hero, Pill, Reg } from '../components/ui';
import { alertStatusPill, COLOR, decisionColor, decisionPill, severityPill } from '../lib/decision';
import { acct, fmtMoney, fmtTime, pretty, shortId } from '../lib/format';
import { useLoad } from '../lib/useLoad';
import { useNow, useStream } from '../realtime/DecisionStream';

const HEADLINE = { BLOCK: 'Blocked', REVIEW: 'Held for review', ALLOW: 'Allowed' } as const;
const NEXT: Record<AlertStatus, AlertStatus[]> = { OPEN: ['INVESTIGATING', 'RESOLVED'], INVESTIGATING: ['RESOLVED'], RESOLVED: [] };

export function Watch() {
  const { events, status, thresholds, historyError, pinnedId, setPinnedId, followFlagged, setFollowFlagged } = useStream();
  const { user } = useAuth();
  const now = useNow(1000);
  const [actionError, setActionError] = useState<string | null>(null);

  // One click pins a decision. Another click on it (or Esc) releases it and the dossier follows the newest decision again.
  const pinnedEvent = pinnedId === null ? null : events.find((e) => e.decisionId === pinnedId) ?? null;
  const pinned = pinnedEvent !== null;
  const newest = (followFlagged ? events.find((e) => e.decision !== 'ALLOW') : events[0]) ?? events[0] ?? null;
  const selected = pinnedEvent ?? newest;
  const pick = (id: number) => setPinnedId(pinnedId === id ? null : id);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => { if (e.key === 'Escape') setPinnedId(null); };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [setPinnedId]);
  const flagged = events.filter((e) => e.decision !== 'ALLOW').length;

  const alerts = useLoad(() => Alerts.list(0, 100), [flagged]);
  const results = useLoad(() => (selected ? Decisions.ruleResults(selected.decisionId) : Promise.resolve(null)), [selected?.decisionId]);
  const alert = selected ? alerts.data?.content.find((a) => a.decisionId === selected.decisionId) : undefined;
  const triggered = results.data?.content.filter((r) => r.triggered) ?? [];

  const lastMinute = events.filter((e) => now - e.at < 60_000).length;
  const count = (d: 'BLOCK' | 'REVIEW' | 'ALLOW') => events.filter((e) => e.decision === d).length;

  async function moveAlert(next: AlertStatus) {
    if (!alert) return;
    setActionError(null);
    try {
      await Alerts.setStatus(alert.id, next);
      alerts.reload();
    } catch (e) {
      setActionError(errMsg(e));
    }
  }

  const strip: [string, string][] = [
    ['Stream', status === 'live' ? 'OPEN' : status.toUpperCase()],
    ['Last 60 s', String(lastMinute)],
    ['Block', String(count('BLOCK'))],
    ['Review', String(count('REVIEW'))],
    ['Allow', String(count('ALLOW'))],
    ['Thresholds', `${thresholds.review} / ${thresholds.block}`],
  ];

  return (
    <>
      <Hero eyebrow="Watch · every decision in the last hour" sub="The clock is the last 60 minutes. The closer to the centre, the riskier.">
        The watch <i>floor.</i>
      </Hero>
      <div className="row strip" style={{ gap: 0, border: '1px solid var(--line)' }}>
        {strip.map(([k, v]) => (
          <div key={k} style={{ flex: '1 1 120px', padding: '12px 16px', borderRight: '1px solid var(--line)' }}>
            <div className="eb">{k}</div>
            <b>{v}</b>
          </div>
        ))}
      </div>
      <details className="help">
        <summary>How to read this screen</summary>
        <div className="body">
          <span><b>Streaming</b> means each decision appears here the moment Argus makes it. The backend pushes it over a WebSocket, so there is no refresh button. The badge at the top right shows the connection.</span>
          <span>The clock is the last 60 minutes. A dot sits at the minute it happened. The closer to the centre, the riskier: past the amber ring it needs review, past the red ring it is blocked. Older dots fade.</span>
          <span>Small green dots are normal customer traffic that runs in the background all the time. Amber and red dots are flagged payments. Press Run on the Simulate page and a burst of amber and red dots appears within seconds.</span>
          <span>The dossier follows the newest decision by default, so you can watch payments flow by. Click a dot or row to pin it and read it in peace, with an arrow on the radar showing who paid whom. Click it again, or press Esc, to release and follow live again.</span>
        </div>
      </details>
      <ErrorNote message={historyError} />

      <div className="row">
        <div style={{ flex: '0 1 640px', minWidth: 340, width: '100%' }}>
          <Reg>
            <Radar events={events} now={now} activeId={selected?.decisionId ?? null} pinned={pinned} onSelect={pick} review={thresholds.review} block={thresholds.block} />
          </Reg>
          <div className="xs mu" style={{ marginTop: 12, letterSpacing: '.1em' }}>
            CLOCK = LAST 60 MIN · DISTANCE FROM CENTRE = RISK · FADE = AGE · CLICK A DOT TO PIN · CLICK AGAIN TO RELEASE
          </div>
        </div>

        <div className="g col" style={{ flex: '1 1 420px' }}>
          {!selected ? (
            <Empty>No decisions yet. Start a scenario on the Simulate page and they will appear here live.</Empty>
          ) : (
            <>
              <div style={{ display: 'flex', gap: 12, alignItems: 'center', flexWrap: 'wrap' }}>
                {pinned ? (
                  <>
                    <span className="eb" style={{ color: '#ECE8DF' }}>● Pinned · {fmtTime(selected.at)} · decision #{selected.decisionId}</span>
                    <button className="btn sm-btn" onClick={() => setPinnedId(null)}>Release · follow live</button>
                  </>
                ) : (
                  <>
                    <span className="eb" style={{ color: COLOR.brand }}>● Following live · {fmtTime(selected.at)} · decision #{selected.decisionId}</span>
                    <div className="seg" role="group" aria-label="What to follow">
                      <button className={!followFlagged ? 'on' : ''} onClick={() => setFollowFlagged(false)} aria-pressed={!followFlagged}>Every payment</button>
                      <button className={followFlagged ? 'on' : ''} onClick={() => setFollowFlagged(true)} aria-pressed={followFlagged}>Flagged only</button>
                    </div>
                  </>
                )}
              </div>
              <div style={{ display: 'flex', alignItems: 'flex-end', gap: 24, flexWrap: 'wrap' }}>
                <div className="num" style={{ fontSize: 150, color: decisionColor[selected.decision] }}>{selected.riskScore}</div>
                <div style={{ paddingBottom: 18 }}>
                  <Pill tone={decisionPill[selected.decision]}>{selected.decision}</Pill>
                  <div className="sf" style={{ fontSize: 34, lineHeight: 1.1, marginTop: 6 }}>{HEADLINE[selected.decision]}</div>
                  <div className="sm">{acct(selected.senderId)} → {acct(selected.receiverId)} · <b>{fmtMoney(selected.amount)}</b></div>
                  <div className="mu xs" title={selected.transactionId}>Transaction {shortId(selected.transactionId)}</div>
                </div>
              </div>
              <p className="sf" style={{ fontSize: 25, lineHeight: 1.3, margin: 0, maxWidth: 520 }}>
                {selected.triggeredRules.length === 0
                  ? 'No rule fired. This payment passed through untouched.'
                  : `${selected.triggeredRules.length === 1 ? 'One rule' : `${selected.triggeredRules.length} rules`} fired: ${selected.triggeredRules.map(pretty).join(', ')}.`}
              </p>

              <div className="hr">
                <div className="eb" style={{ marginBottom: 8 }}>
                  What scored · {results.data ? `${results.data.content.length} rules evaluated` : 'loading'}
                </div>
                <ErrorNote message={results.error} onRetry={results.reload} />
                {triggered.map((r) => (
                  <div key={r.decisionResultId} style={{ marginTop: 12 }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between' }} className="sm">
                      <span><b>{pretty(r.ruleCode)}</b> <span className="mu">v{r.ruleVersion}</span></span>
                      <b>+{r.contributionScore}</b>
                    </div>
                    <div className="bar" style={{ marginTop: 6 }}><i style={{ width: `${Math.min(100, r.contributionScore)}%`, background: COLOR.amber }} /></div>
                  </div>
                ))}
              </div>

              {alert && (
                <div className="hr" style={{ display: 'flex', gap: 12, alignItems: 'center', flexWrap: 'wrap' }}>
                  <span className="eb">Alert #{alert.id}</span>
                  <Pill tone={severityPill[alert.severity]}>{alert.severity}</Pill>
                  <Pill tone={alertStatusPill[alert.status]}>{alert.status}</Pill>
                  {user && can.triageAlerts(user.role) && NEXT[alert.status].map((n) => (
                    <button key={n} className="btn sm-btn" onClick={() => void moveAlert(n)}>{n === 'INVESTIGATING' ? 'Investigate' : 'Resolve'}</button>
                  ))}
                </div>
              )}
              <ErrorNote message={actionError} />
              <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap' }}>
                <Link className="btn p" style={{ display: 'inline-flex', alignItems: 'center', textDecoration: 'none' }} to={`/trace?decision=${selected.decisionId}`}>Trace this decision →</Link>
                {alert && user && can.workCases(user.role) && (
                  <Link className="btn" style={{ display: 'inline-flex', alignItems: 'center', textDecoration: 'none' }} to="/cases" state={{ alertId: alert.id }}>Open case</Link>
                )}
              </div>
            </>
          )}
        </div>
      </div>

      <div>
        <div className="eb" style={{ marginBottom: 8 }}>Latest decisions</div>
        <div className="list">
          {events.length === 0 && <Empty>Waiting for the first decision…</Empty>}
          {events.slice(0, 8).map((e) => (
            <button key={e.decisionId} className={`item ${e.decisionId === selected?.decisionId ? 'sel' : ''}`} onClick={() => pick(e.decisionId)} aria-pressed={e.decisionId === pinnedId}>
              <Iris score={e.riskScore} size={40} color={decisionColor[e.decision]} fontSize={12} />
              <span className="mu t">{fmtTime(e.at)}</span>
              <b className="grow">{e.senderId ? `${acct(e.senderId)} → ${acct(e.receiverId)}` : shortId(e.transactionId)} <span className="mu xs">{fmtMoney(e.amount)}</span></b>
              <Pill tone={decisionPill[e.decision]}>{e.decision}</Pill>
              <span className="mu xs">{e.triggeredRules.map(pretty).join(' · ') || 'no rules fired'}</span>
            </button>
          ))}
        </div>
      </div>
    </>
  );
}
