import { useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { Alerts, Decisions } from '../api/endpoints';
import { Iris } from '../components/Iris';
import { Empty, ErrorNote, Hero, Pill } from '../components/ui';
import { COLOR, decisionColor, decisionPill, severityPill } from '../lib/decision';
import { acct, compact, fmtMoney, fmtTime, pretty, shortId } from '../lib/format';
import { useLoad } from '../lib/useLoad';
import { useStream } from '../realtime/DecisionStream';

function evidenceEntries(details: Record<string, unknown>): [string, string][] {
  const ev = details.evidence;
  if (ev && typeof ev === 'object' && !Array.isArray(ev)) return Object.entries(ev as Record<string, unknown>).map(([k, v]) => [k, compact(v)]);
  if (ev !== undefined && ev !== null) return [['evidence', compact(ev)]];
  return [];
}

export function Trace() {
  const { events, thresholds } = useStream();
  const [params, setParams] = useSearchParams();
  const [onlyFlagged, setOnlyFlagged] = useState(false);

  const list = events.filter((e) => !onlyFlagged || e.decision !== 'ALLOW');
  const wanted = Number(params.get('decision'));
  const selected = events.find((e) => e.decisionId === wanted) ?? list[0] ?? null;

  const results = useLoad(() => (selected ? Decisions.ruleResults(selected.decisionId) : Promise.resolve(null)), [selected?.decisionId]);
  const alerts = useLoad(() => Alerts.list(0, 100), [selected?.decisionId]);
  const alert = selected ? alerts.data?.content.find((a) => a.decisionId === selected.decisionId) : undefined;

  const rows = results.data?.content ?? [];
  const triggered = rows.filter((r) => r.triggered);
  const lag = selected?.transactionAt && Number.isFinite(selected.transactionAt) ? selected.at - selected.transactionAt : null;

  const stages = selected
    ? [
        { n: 'Ingest', d: `${acct(selected.senderId)} → ${acct(selected.receiverId)}`, v: selected.transactionAt ? fmtTime(selected.transactionAt) : 'received' },
        { n: 'Rules', d: `${rows.length} evaluated`, v: `${triggered.length} fired` },
        { n: 'Decide', d: `${thresholds.review} review · ${thresholds.block} block`, v: `${selected.riskScore} → ${selected.decision}` },
        { n: 'Persist', d: 'decision + rule results', v: alert ? `alert #${alert.id}` : selected.decision === 'ALLOW' ? 'no alert' : 'no alert found' },
        { n: 'Notify', d: '/topic/decisions', v: lag !== null ? `${Math.max(0, Math.round(lag))} ms after txn` : fmtTime(selected.at) },
      ]
    : [];

  // Score assembly
  const W = 640;
  const x = (s: number) => 10 + (W - 20) * (Math.min(100, s) / 100);
  let acc = 0;
  const segs = triggered.map((r) => {
    const from = acc;
    acc = Math.min(100, acc + r.contributionScore);
    return { r, from, to: acc };
  });

  const written = selected
    ? JSON.stringify(
        { decisionId: selected.decisionId, transactionId: selected.transactionId, senderId: selected.senderId, receiverId: selected.receiverId, amount: selected.amount, decision: selected.decision, riskScore: selected.riskScore, triggeredRules: selected.triggeredRules, reviewThreshold: thresholds.review, blockThreshold: thresholds.block },
        null,
        2,
      )
    : '';

  return (
    <>
      <Hero eyebrow="Trace · one decision, start to finish" sub="Every rule, what it saw, and how the score was built.">
        Why it was <i>decided.</i>
      </Hero>
      <div className="row">
        <div style={{ flex: '0 1 380px', minWidth: 300, width: '100%' }}>
          <div className="chips" style={{ marginBottom: 12 }}>
            <button className={`chip ${!onlyFlagged ? 'on' : ''}`} onClick={() => setOnlyFlagged(false)}>All</button>
            <button className={`chip ${onlyFlagged ? 'on' : ''}`} onClick={() => setOnlyFlagged(true)}>Flagged only</button>
          </div>
          <div className="list" style={{ maxHeight: 640, overflowY: 'auto' }}>
            {list.length === 0 && <Empty>No decisions to show.</Empty>}
            {list.slice(0, 60).map((e) => (
              <button key={e.decisionId} className={`item ${e.decisionId === selected?.decisionId ? 'sel' : ''}`} onClick={() => setParams({ decision: String(e.decisionId) })}>
                <Iris score={e.riskScore} size={36} color={decisionColor[e.decision]} fontSize={11} />
                <span className="mu xs t">{fmtTime(e.at)}</span>
                <b className="grow xs">{e.senderId ? `${acct(e.senderId)} → ${acct(e.receiverId)}` : shortId(e.transactionId)} <span className="mu">{fmtMoney(e.amount)}</span></b>
                <Pill tone={decisionPill[e.decision]}>{e.decision}</Pill>
              </button>
            ))}
          </div>
        </div>

        <div className="g col" style={{ flex: '1 1 640px' }}>
          {!selected ? (
            <Empty>Select a decision on the left.</Empty>
          ) : (
            <>
              <div className="eb">Decision #{selected.decisionId} · {acct(selected.senderId)} → {acct(selected.receiverId)} · {fmtMoney(selected.amount)} · {shortId(selected.transactionId)}</div>
              <div className="row" style={{ gap: 18 }}>
                {stages.map((s, i) => (
                  <div className="stage" key={s.n}>
                    <div className="xs mu">0{i + 1}</div>
                    <div className="sf">{s.n}</div>
                    <div className="xs mu">{s.d}</div>
                    <div style={{ marginTop: 6, color: COLOR.brand }}>{s.v}</div>
                  </div>
                ))}
              </div>

              <div>
                <div className="eb" style={{ marginBottom: 6 }}>Rules ledger · what each rule saw</div>
                <ErrorNote message={results.error} onRetry={results.reload} />
                <div className="tbl-wrap">
                  <table className="tbl">
                    <thead><tr><th>Rule</th><th>Result</th><th>Evidence</th><th style={{ textAlign: 'right' }}>Points</th></tr></thead>
                    <tbody>
                      {rows.map((r) => (
                        <tr key={r.decisionResultId} style={{ opacity: r.triggered ? 1 : 0.7 }}>
                          <td><b>{pretty(r.ruleCode)}</b> <span className="mu xs">v{r.ruleVersion}</span></td>
                          <td><Pill tone={r.triggered ? 'rev' : 'gry'}>{r.triggered ? 'FIRED' : 'QUIET'}</Pill></td>
                          <td className="xs mu">{evidenceEntries(r.evaluationDetails).map(([k, v]) => `${k}=${v}`).join(' · ') || '—'}</td>
                          <td style={{ textAlign: 'right', color: r.triggered ? COLOR.amber : undefined }}><b>{r.triggered ? `+${r.contributionScore}` : '0'}</b></td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
                {rows.length === 0 && !results.loading && !results.error && <Empty>No rule results stored for this decision.</Empty>}
              </div>

              <div className="row" style={{ gap: 36 }}>
                <div className="g">
                  <div className="eb" style={{ marginBottom: 6 }}>Score assembly</div>
                  <svg viewBox={`0 0 ${W} 100`} role="img" aria-label={`Score builds to ${selected.riskScore} from ${triggered.length} fired rules`} style={{ width: '100%' }}>
                    <rect x={10} y={34} width={W - 20} height={16} fill="#1A1D28" />
                    {segs.map(({ r, from, to }, i) => (
                      <g key={r.decisionResultId}>
                        <rect x={x(from) + (i ? 2 : 0)} y={34} width={Math.max(0, x(to) - x(from) - (i ? 2 : 0))} height={16} fill={COLOR.amber} opacity={i % 2 ? 0.7 : 1} />
                        <text x={(x(from) + x(to)) / 2} y={26} textAnchor="middle" fill="#ECE8DF" fontFamily="IBM Plex Mono, monospace" fontSize={11}>+{r.contributionScore}</text>
                      </g>
                    ))}
                    <line x1={x(thresholds.review)} y1={20} x2={x(thresholds.review)} y2={64} stroke={COLOR.amber} strokeDasharray="3 3" />
                    <line x1={x(thresholds.block)} y1={20} x2={x(thresholds.block)} y2={64} stroke={COLOR.ember} strokeDasharray="3 3" />
                    <text x={x(thresholds.review)} y={80} textAnchor="middle" fill={COLOR.amber} fontFamily="IBM Plex Mono, monospace" fontSize={11}>REVIEW {thresholds.review}</text>
                    <text x={x(thresholds.block)} y={80} textAnchor="middle" fill={COLOR.ember} fontFamily="IBM Plex Mono, monospace" fontSize={11}>BLOCK {thresholds.block}</text>
                    <text x={W - 10} y={95} textAnchor="end" fill="#ECE8DF" fontFamily="IBM Plex Mono, monospace" fontSize={12} fontWeight={600}>TOTAL {selected.riskScore}</text>
                  </svg>
                  {alert && (
                    <div style={{ display: 'flex', gap: 10, alignItems: 'center', marginTop: 8 }}>
                      <span className="eb">Alert #{alert.id}</span><Pill tone={severityPill[alert.severity]}>{alert.severity}</Pill>
                      <Link to="/cases" state={{ alertId: alert.id }} className="xs">Open a case →</Link>
                    </div>
                  )}
                </div>
                <div className="g">
                  <div className="eb" style={{ marginBottom: 6 }}>Decision written</div>
                  <pre className="code">{written}</pre>
                </div>
              </div>
            </>
          )}
        </div>
      </div>
    </>
  );
}
