import {useEffect, useMemo, useRef, useState} from 'react';
import {errMsg} from '../api/client';
import {Simulator} from '../api/endpoints';
import type {ScenarioConfig, ScenarioType, SimulationStatus} from '../api/types';
import {can, useAuth} from '../auth/AuthContext';
import {ErrorNote, Hero, Pill} from '../components/ui';
import {COLOR, decisionColor, decisionPill} from '../lib/decision';
import {loadActiveConfigs} from '../lib/data';
import {build, describe, FIELDS, freshValues, TYPES, type Cfgs} from '../lib/scenarios';
import {acct, fmtMoney, fmtTime, pretty} from '../lib/format';
import {useLoad} from '../lib/useLoad';
import {useStream} from '../realtime/DecisionStream';

function hintFor(type: ScenarioType, message: string): string | null {
    const m = message.toLowerCase();
    if (m.includes('invalid amount configuration'))
        return 'The total must be between (payments × SIMULATOR_MIN_AMOUNT) and (payments × SIMULATOR_FRAUD_MAX_AMOUNT) in the backend .env. See BACKEND_NOTES.md: structuring also needs a backend change to land inside the rule band.';
    if (m.includes('new payee')) return 'The amount must be at least SIMULATOR_HIGH_AMOUNT_THRESHOLD and at most SIMULATOR_FRAUD_MAX_AMOUNT (backend .env), and both accounts must be in 1001–1090.';
    if (m.includes('account takeover')) return 'The amount must be between SIMULATOR_MIN_AMOUNT and SIMULATOR_FRAUD_MAX_AMOUNT, the device id must be a positive number, and the IP must be a valid IPv4 address.';
    if (m.includes('ip and device')) return "The device id and IP must both differ from the account's normal ones (normal devices are 5001 and up, normal IPs look like 10.0.x.y).";
    if (m.includes('flagged')) return 'The sender must be 1001–1090, the recipient must be 1091–1100, and the amount must be between SIMULATOR_MIN_AMOUNT and SIMULATOR_MAX_AMOUNT with at most 2 decimals.';
    if (m.includes('running')) return 'A simulation is already running. Wait for it to finish or press Cancel.';
    if (m.includes('invalid id') || m.includes('recipient id') || m.includes('source account')) return 'Every account id must be in 1001–1090 (1091–1100 for flagged recipients), distinct, and the sender and recipient must differ.';
    return type ? null : null;
}

const STATUS_TONE: Record<SimulationStatus, string> = {
    IDLE: 'gry',
    RUNNING: 'shd',
    COMPLETED: 'alw',
    CANCELLED: 'rev',
    FAILED: 'blk'
};

export function Simulate() {
    const {user} = useAuth();
    const allowed = !!user && can.simulate(user.role);
    const {events, thresholds} = useStream();
    const cfgLoad = useLoad(loadActiveConfigs, []);
    const cfgs: Cfgs = cfgLoad.data ?? {};

    const [type, setType] = useState<ScenarioType>('ACCOUNT_TAKEOVER');
    const [vals, setVals] = useState<Record<string, string>>({});
    const [autoFresh, setAutoFresh] = useState(true);
    const [status, setStatus] = useState<SimulationStatus | null>(null);
    const [run, setRun] = useState<{ at: number; body: ScenarioConfig } | null>(null);
    const [busy, setBusy] = useState(false);
    const [error, setError] = useState<string | null>(null);
    const used = useRef(new Set<number>());
    const touched = useRef(new Set<ScenarioType>());

    const typical = useMemo(() => {
        const amts = events.filter((e) => e.decision === 'ALLOW' && e.amount).map((e) => e.amount as number).sort((a, b) => a - b);
        return amts.length ? amts[Math.floor(amts.length / 2)] : null;
    }, [events]);

    function applyFresh(t: ScenarioType) {
        const fresh = freshValues(t, cfgs, used.current, typical);
        setVals((v) => {
            const next = {...v};
            for (const [k, val] of Object.entries(fresh)) next[`${t}.${k}`] = val;
            return next;
        });
        touched.current.delete(t);
    }

    // Fill each scenario with sensible values the first time it is shown, and again once the live rule thresholds arrive.
    useEffect(() => {
        if (!touched.current.has(type)) applyFresh(type);
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, [type, cfgLoad.data]);

    // Poll the simulator while this page is open.
    useEffect(() => {
        if (!allowed) return;
        let alive = true;
        const tick = () => Simulator.status().then((s) => alive && setStatus(s)).catch(() => alive && setStatus(null));
        tick();
        const id = setInterval(tick, 1500);
        return () => {
            alive = false;
            clearInterval(id);
        };
    }, [allowed]);

    const body = useMemo(() => build(type, vals), [type, vals]);
    const running = status === 'RUNNING';
    const info = describe(type, cfgs, thresholds.review, thresholds.block);

    // Decisions from this run: same sender (and recipient when the scenario fixes it), since it started.
    const runEvents = useMemo(() => {
        if (!run) return [];
        const b = run.body as Record<string, unknown>;
        const nums = (x: unknown): number[] => (Array.isArray(x) ? x.filter((n): n is number => typeof n === 'number') : typeof x === 'number' ? [x] : []);
        const senders = new Set([...nums(b.sourceAccountId), ...nums(b.sourceAccountIds), ...nums(b.accountId), ...nums(b.senderAccountId)]);
        const recips = new Set([...nums(b.recipientId), ...nums(b.recipientIds), ...nums(b.newRecipientId), ...nums(b.flaggedRecipientId)]);
        return events
            .filter((e) => e.at >= run.at - 2000 && senders.has(Number(e.senderId)) && (recips.size === 0 || recips.has(Number(e.receiverId))))
            .sort((a, b) => a.at - b.at)
            .slice(0, 100);
    }, [events, run]);

    const counts = {BLOCK: 0, REVIEW: 0, ALLOW: 0};
    const fired = new Map<string, number>();
    for (const e of runEvents) {
        counts[e.decision] += 1;
        for (const r of e.triggeredRules) fired.set(r, (fired.get(r) ?? 0) + 1);
    }

    async function start() {
        setBusy(true);
        setError(null);
        const sent = build(type, vals);
        try {
            await Simulator.start(sent);
            setRun({at: Date.now(), body: sent});
            setStatus('RUNNING');
            if (autoFresh) applyFresh(type);
        } catch (e) {
            setError(errMsg(e));
        } finally {
            setBusy(false);
        }
    }

    async function cancel() {
        setBusy(true);
        setError(null);
        try {
            await Simulator.cancel();
        } catch (e) {
            setError(errMsg(e));
        } finally {
            setBusy(false);
        }
    }

    const hint = error ? hintFor(type, error) : null;

    return (
        <>
            <Hero eyebrow="Simulator · staged fraud through the real pipeline"
                  sub="Each run publishes labelled events to Kafka. Argus judges them like real payments.">
                Stage an <i>attack.</i>
            </Hero>
            {!allowed && <div className="note">The simulator needs the ANALYST or ADMIN role.</div>}

            <details className="help">
                <summary>How the live stream works</summary>
                <div className="body">
                    <span><b>Streaming</b> means Argus pushes every decision to the browser the instant it is made, over a WebSocket. Nothing here polls.</span>
                    <span>When you press Run, the backend creates the events, publishes them one by one to Kafka (spaced out like real traffic), the engine scores each one, saves it, and broadcasts it. Each broadcast becomes a dot on Watch and a row below.</span>
                    <span>Background traffic from random customer accounts flows all the time as well, so Watch is never empty. Simulator events are labelled <b>fraud</b>, background events <b>legitimate</b>. That is how the Proof page measures recall.</span>
                    <span>The engine remembers recent activity (up to 23 hours). Repeating the same accounts, device or IP means they are no longer "new", so rules like New Payee and Account Takeover stay quiet. That is why each run picks fresh accounts for you.</span>
                </div>
            </details>

            <div className="row">
                <div style={{flex: '0 1 380px', minWidth: 280, width: '100%'}}>
                    <div className="eb" style={{marginBottom: 6}}>Scenario</div>
                    <div className="list">
                        {TYPES.map((t) => (
                            <button key={t} className={`item ${t === type ? 'sel' : ''}`} onClick={() => setType(t)}
                                    aria-pressed={t === type}>
                                <span className="sf grow"
                                      style={{color: t === type ? COLOR.brand : undefined}}>{pretty(t)}</span>
                            </button>
                        ))}
                    </div>
                </div>

                <div className="g col" style={{flex: '1 1 460px'}}>
                    <div className="eb">{pretty(type)} · parameters</div>
                    <p className="mu sm" style={{margin: 0}}>
                        This rule {info.rule}.{info.effect && <> <b style={{color: COLOR.amber}}>{info.effect}.</b></>}
                    </p>
                    <div className="row" style={{gap: 16}}>
                        {FIELDS[type].map((f) => (
                            <div className="field" key={`${type}-${f.key}`} style={{flex: '1 1 200px'}}>
                                <label htmlFor={`f-${f.key}`}>{f.label}</label>
                                <input
                                    id={`f-${f.key}`}
                                    className="in"
                                    value={vals[`${type}.${f.key}`] ?? ''}
                                    disabled={!allowed}
                                    onChange={(e) => {
                                        touched.current.add(type);
                                        setVals((v) => ({...v, [`${type}.${f.key}`]: e.target.value}));
                                    }}
                                />
                            </div>
                        ))}
                    </div>
                    <label style={{
                        display: 'flex',
                        gap: 10,
                        alignItems: 'center',
                        minHeight: 44,
                        textTransform: 'none',
                        letterSpacing: 0
                    }}>
                        <input type="checkbox" checked={autoFresh} onChange={(e) => setAutoFresh(e.target.checked)}
                               style={{width: 20, height: 20}}/>
                        Pick fresh accounts, device and IP after every run
                    </label>
                    <ErrorNote message={error}/>
                    {hint && <div className="note">{hint}</div>}
                    <div style={{display: 'flex', gap: 12, alignItems: 'center', flexWrap: 'wrap'}}>
                        <button className="btn p" disabled={!allowed || busy || running}
                                onClick={() => void start()}>Run scenario →
                        </button>
                        <button className="btn" disabled={!allowed || busy} onClick={() => applyFresh(type)}>New random
                            values
                        </button>
                        <button className="btn d" disabled={!allowed || busy || !running}
                                onClick={() => void cancel()}>Cancel
                        </button>
                        {status && <Pill tone={STATUS_TONE[status]}>{status}</Pill>}
                    </div>
                    <details className="help">
                        <summary>Request body that will be sent</summary>
                        <pre className="code" style={{marginBottom: 12}}>{JSON.stringify(body, null, 2)}</pre>
                    </details>
                </div>
            </div>

            <div className="hr">
                <div className="eb" style={{marginBottom: 14}}>
                    {run ? `Live results · ${pretty(String((run.body as {
                        type: string
                    }).type))} · ${runEvents.length} decisions` : 'Live results · start a scenario to see decisions arrive'}
                </div>
                {run && (
                    <div className="row">
                        <div style={{flex: '1 1 560px', minWidth: 0}}>
                            <svg viewBox={`0 0 640 ${Math.ceil(Math.max(20, runEvents.length) / 20) * 50 + 10}`}
                                 role="img"
                                 aria-label={`${runEvents.length} decisions: ${counts.BLOCK} blocked, ${counts.REVIEW} review, ${counts.ALLOW} allowed`}
                                 style={{width: '100%', maxWidth: 660, display: 'block'}}>
                                {Array.from({length: Math.max(20, runEvents.length)}, (_, i) => {
                                    const x = 24 + (i % 20) * 31;
                                    const y = 26 + Math.floor(i / 20) * 50;
                                    const e = runEvents[i];
                                    if (!e) return <circle key={i} cx={x} cy={y} r={6} fill="none" stroke="#2B3040"
                                                           strokeDasharray="2 3"/>;
                                    const c = decisionColor[e.decision];
                                    return e.decision === 'ALLOW'
                                        ? <circle key={i} cx={x} cy={y} r={9} fill="none" stroke={c} strokeWidth={2}>
                                            <title>{`ALLOW ${e.riskScore}`}</title></circle>
                                        : <circle key={i} cx={x} cy={y} r={10} fill={c}>
                                            <title>{`${e.decision} ${e.riskScore}`}</title></circle>;
                                })}
                            </svg>
                            <div className="xs"
                                 style={{display: 'flex', gap: 22, flexWrap: 'wrap', margin: '8px 0 16px'}}>
                                <span style={{color: COLOR.ember}}>● blocked {counts.BLOCK}</span>
                                <span style={{color: COLOR.amber}}>● review {counts.REVIEW}</span>
                                <span style={{color: COLOR.mint}}>○ allowed {counts.ALLOW}</span>
                            </div>
                            <div className="tbl-wrap" style={{maxHeight: 360, overflowY: 'auto'}}>
                                <table className="tbl">
                                    <thead>
                                    <tr>
                                        <th>Time</th>
                                        <th>Payment</th>
                                        <th>Score</th>
                                        <th>Decision</th>
                                        <th>Rules fired</th>
                                    </tr>
                                    </thead>
                                    <tbody>
                                    {runEvents.map((e) => (
                                        <tr key={e.decisionId}>
                                            <td className="xs">{fmtTime(e.at)}</td>
                                            <td className="xs">{acct(e.senderId)} → {acct(e.receiverId)} · {fmtMoney(e.amount)}</td>
                                            <td><b>{e.riskScore}</b></td>
                                            <td><Pill tone={decisionPill[e.decision]}>{e.decision}</Pill></td>
                                            <td className="xs mu">{e.triggeredRules.map(pretty).join(' · ') || 'none'}</td>
                                        </tr>
                                    ))}
                                    </tbody>
                                </table>
                            </div>
                            {runEvents.length === 0 && <div className="empty">Waiting for the first decision…</div>}
                        </div>
                        <div className="g" style={{flex: '1 1 260px'}}>
                            <div className="eb" style={{marginBottom: 6}}>Rules that fired</div>
                            <div className="list">
                                {fired.size === 0 && <div className="empty">Nothing yet.</div>}
                                {[...fired.entries()].sort((a, b) => b[1] - a[1]).map(([code, n]) => (
                                    <div key={code} className="item" style={{cursor: 'default'}}>
                                        <b className="grow">{pretty(code)}</b>
                                        {code === (run.body as { type: string }).type &&
                                            <Pill tone="rev">EXPECTED</Pill>}
                                        <b>{n}</b>
                                    </div>
                                ))}
                            </div>
                            <div className="xs mu" style={{marginTop: 10}}>
                                Early payments of a fan-out, fan-in or velocity burst are allowed on purpose: the rule
                                only fires once the threshold is reached. Those count as missed fraud on the Proof page.
                            </div>
                        </div>
                    </div>
                )}
            </div>
        </>
    );
}