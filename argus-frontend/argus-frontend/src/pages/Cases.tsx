import {useEffect, useMemo, useState, type FormEvent} from 'react';
import {useLocation} from 'react-router-dom';
import {errMsg} from '../api/client';
import {Alerts, Cases as CasesApi} from '../api/endpoints';
import type {Alert, CaseSummary, Decision, Severity} from '../api/types';
import {can, useAuth} from '../auth/AuthContext';
import {FlowGraph, Spider, type SpiderNode} from '../components/graphs';
import {Iris} from '../components/Iris';
import {Empty, ErrorNote, Hero, Pill, Reg} from '../components/ui';
import {alertStatusPill, COLOR, decisionColor, decisionPill, severityColor, severityPill} from '../lib/decision';
import {fetchPages, useDecisionMap} from '../lib/data';
import {acct, fmtDateTime, fmtMoney, parseUtc, pretty} from '../lib/format';
import {useLoad} from '../lib/useLoad';

const RULES = ['VELOCITY_BURST', 'FAN_OUT', 'FAN_IN', 'STRUCTURING', 'NEW_PAYEE_HIGH_AMOUNT', 'ACCOUNT_TAKEOVER', 'FLAGGED_RECIPIENT'] as const;
const SEV_RANK: Record<Severity, number> = {LOW: 0, MEDIUM: 1, HIGH: 2, CRITICAL: 3};
const SEV_SCORE: Record<Severity, number> = {LOW: 25, MEDIUM: 50, HIGH: 75, CRITICAL: 100};
const RADIUS: Record<Severity, number> = {LOW: 8, MEDIUM: 10, HIGH: 12, CRITICAL: 14};
const FLOW = ['OPEN', 'INVESTIGATING', 'CLOSED'] as const;

interface Member {
    alert: Alert;
    dec: Decision
}

function Constellation({alerts, priority}: { alerts: Alert[]; priority: Severity }) {
    const cx = 280;
    const cy = 200;
    return (
        <svg viewBox="0 0 560 400" role="img" aria-label={`Case with ${alerts.length} linked alerts`}
             style={{width: '100%', display: 'block'}}>
            <circle cx={cx} cy={cy} r={135} fill="none" stroke="#2B3040" strokeDasharray="1 5"/>
            {alerts.map((a, i) => {
                const ang = (i / Math.max(1, alerts.length)) * Math.PI * 2 - Math.PI / 2;
                const x = cx + 135 * Math.cos(ang);
                const y = cy + 135 * Math.sin(ang);
                const c = severityColor[a.severity];
                return (
                    <g key={a.id}>
                        <line x1={cx} y1={cy} x2={x} y2={y} stroke={c} strokeOpacity=".5"/>
                        <circle cx={x} cy={y} r={RADIUS[a.severity] + 6} fill="#06070B" stroke={c}/>
                        <circle cx={x} cy={y} r={RADIUS[a.severity] / 2.2} fill={c}/>
                    </g>
                );
            })}
            <circle cx={cx} cy={cy} r={50} fill="#1A0B0A" stroke={severityColor[priority]} strokeWidth={2}/>
            <text x={cx} y={cy + 8} textAnchor="middle" fill="#ECE8DF" fontFamily="Instrument Serif, serif"
                  fontSize={26}>{alerts.length}</text>
        </svg>
    );
}

export function Cases() {
    const {user} = useAuth();
    const location = useLocation();
    const prefillAlert = (location.state as { alertId?: number } | null)?.alertId ?? null;
    const writable = !!user && can.workCases(user.role);

    const decisions = useDecisionMap(10);
    const overview = useLoad(async () => {
        const [alerts, cases] = await Promise.all([fetchPages<Alert>(Alerts.list, 10), CasesApi.list(0, 50)]);
        const details = await Promise.all(cases.content.map((c) => CasesApi.detail(c.id)));
        const linkedTo = new Map<number, number>();
        details.forEach((d) => d.alertResponses.forEach((a) => linkedTo.set(a.id, d.response.id)));
        return {alerts, cases: cases.content, linkedTo, total: cases.totalElements};
    }, []);

    const [selectedId, setSelectedId] = useState<number | null>(null);
    const [view, setView] = useState<'rules' | 'case'>(prefillAlert ? 'case' : 'rules');
    const [blockOnly, setBlockOnly] = useState(false);
    const [rule, setRule] = useState<string>('FAN_IN');
    const [showForm, setShowForm] = useState(prefillAlert !== null);
    const [error, setError] = useState<string | null>(null);
    const [info, setInfo] = useState<string | null>(null);
    const [busy, setBusy] = useState(false);
    const [title, setTitle] = useState(prefillAlert ? `Investigate alert #${prefillAlert}` : '');
    const [description, setDescription] = useState('');
    const [priority, setPriority] = useState<Severity>('MEDIUM');
    const [note, setNote] = useState('');
    const [assignee, setAssignee] = useState('');
    const [alertToLink, setAlertToLink] = useState('');
    const [addTo, setAddTo] = useState('');

    const detail = useLoad(() => (selectedId ? CasesApi.detail(selectedId) : Promise.resolve(null)), [selectedId]);

    // ---------- rule clusters ----------
    const groups = useMemo(() => {
        const g: Record<string, Member[]> = Object.fromEntries(RULES.map((r) => [r, [] as Member[]]));
        const ov = overview.data;
        const dm = decisions.data;
        if (!ov || !dm) return g;
        for (const alert of ov.alerts) {
            if (ov.linkedTo.has(alert.id) || alert.status === 'RESOLVED') continue;
            const dec = dm.get(alert.decisionId);
            if (!dec) continue;
            if (blockOnly && dec.decision !== 'BLOCK') continue;
            for (const r of dec.decisionReasons?.triggeredRules ?? []) if (g[r]) g[r].push({alert, dec});
        }
        return g;
    }, [overview.data, decisions.data, blockOnly]);
    const members = groups[rule] ?? [];
    const openCases = (overview.data?.cases ?? []).filter((c) => c.status !== 'CLOSED');

    const spiderNodes: SpiderNode[] = members.map(({alert, dec}) => ({
        id: alert.id,
        color: decisionColor[dec.decision],
        r: RADIUS[alert.severity],
        label: `#${alert.id}`,
        title: `Alert #${alert.id} · ${dec.decision} ${dec.riskScore} · ${acct(dec.senderId)} → ${acct(dec.receiverId)} · ${fmtMoney(dec.amount)}`,
    }));

    async function linkAll(caseId: number, list: Member[]): Promise<number> {
        let failed = 0;
        for (let i = 0; i < list.length; i++) {
            setInfo(`Linking alert ${i + 1} of ${list.length}…`);
            try {
                await CasesApi.linkAlert(caseId, list[i].alert.id);
            } catch {
                failed += 1;
            }
        }
        return failed;
    }

    async function createFromGroup() {
        if (members.length === 0) return;
        setBusy(true);
        setError(null);
        setInfo(null);
        try {
            const top = members.reduce<Severity>((m, x) => (SEV_RANK[x.alert.severity] > SEV_RANK[m] ? x.alert.severity : m), 'LOW');
            const senders = [...new Set(members.map((m) => m.dec.senderId))].slice(0, 6).map(acct).join(', ');
            const c = await CasesApi.create(
                `${pretty(rule)} cluster · ${members.length} alerts`.slice(0, 255),
                `${members.length} ${blockOnly ? 'blocked' : 'flagged'} payments triggered ${pretty(rule)}. Senders include ${senders}.`,
                top,
            );
            const failed = await linkAll(c.id, members);
            setInfo(failed ? `Case ${c.caseReference} created. ${failed} alert(s) could not be linked.` : `Case ${c.caseReference} created with ${members.length} alerts.`);
            await refreshAll(c.id);
        } catch (e) {
            setError(errMsg(e));
        } finally {
            setBusy(false);
        }
    }

    async function addGroupToCase() {
        const id = Number(addTo);
        if (!id || members.length === 0) return;
        setBusy(true);
        setError(null);
        setInfo(null);
        try {
            const failed = await linkAll(id, members);
            setInfo(failed ? `Linked ${members.length - failed} of ${members.length} alerts.` : `Linked all ${members.length} alerts.`);
            await refreshAll(id);
        } catch (e) {
            setError(errMsg(e));
        } finally {
            setBusy(false);
        }
    }

    async function refreshAll(openCaseId?: number) {
        overview.reload();
        detail.reload();
        if (openCaseId) {
            setSelectedId(openCaseId);
            setView('case');
        }
    }

    // ---------- single case ----------
    useEffect(() => {
        if (selectedId === null && overview.data?.cases[0] && !showForm) setSelectedId(overview.data.cases[0].id);
    }, [overview.data, selectedId, showForm]);

    async function act(fn: () => Promise<unknown>) {
        setBusy(true);
        setError(null);
        setInfo(null);
        try {
            await fn();
            overview.reload();
            detail.reload();
        } catch (e) {
            setError(errMsg(e));
        } finally {
            setBusy(false);
        }
    }

    async function createCase(e: FormEvent) {
        e.preventDefault();
        setBusy(true);
        setError(null);
        try {
            const created: CaseSummary = await CasesApi.create(title.trim(), description.trim(), priority);
            if (prefillAlert) {
                try {
                    await CasesApi.linkAlert(created.id, prefillAlert);
                } catch (err) {
                    setError(`Case created, but the alert could not be linked: ${errMsg(err)}`);
                }
            }
            setShowForm(false);
            setTitle('');
            setDescription('');
            await refreshAll(created.id);
        } catch (err) {
            setError(errMsg(err));
        } finally {
            setBusy(false);
        }
    }

    const c = detail.data?.response ?? null;
    const linked = detail.data?.alertResponses ?? [];
    const events = [...(detail.data?.caseEventResponses ?? [])].sort((a, b) => parseUtc(a.createdAt) - parseUtc(b.createdAt));
    const closed = c?.status === 'CLOSED';
    const linkable = (overview.data?.alerts ?? []).filter((a) => !overview.data?.linkedTo.has(a.id) && a.status !== 'RESOLVED');
    const flowEdges = linked.flatMap((a) => {
        const d = decisions.data?.get(a.decisionId);
        return d && d.senderId && d.receiverId ? [{
            from: d.senderId,
            to: d.receiverId,
            amount: Number(d.amount) || 0,
            color: decisionColor[d.decision]
        }] : [];
    });

    return (
        <>
            <Hero eyebrow="Cases · investigations" sub="Group the alerts of one rule into a single case, then work it.">
                {view === 'case' && c ? <>{c.title.length > 34 ? `${c.title.slice(0, 34)}…` : c.title}</> : <>Open <i>cases.</i></>}
            </Hero>
            <ErrorNote message={error ?? overview.error ?? decisions.error ?? detail.error} onRetry={() => {
                overview.reload();
                decisions.reload();
                detail.reload();
            }}/>
            {info && <div className="note ok">{info}</div>}

            <div className="seg" role="tablist" aria-label="Cases view" style={{alignSelf: 'flex-start'}}>
                <button className={view === 'rules' ? 'on' : ''} onClick={() => setView('rules')} role="tab"
                        aria-selected={view === 'rules'}>By rule
                </button>
                <button className={view === 'case' ? 'on' : ''} onClick={() => setView('case')} role="tab"
                        aria-selected={view === 'case'}>Cases ({overview.data?.total ?? 0})
                </button>
            </div>

            {view === 'rules' && (
                <>
                    <div style={{display: 'flex', gap: 16, alignItems: 'center', flexWrap: 'wrap'}}>
                        <div className="seg">
                            <button className={!blockOnly ? 'on' : ''} onClick={() => setBlockOnly(false)}>All flagged
                            </button>
                            <button className={blockOnly ? 'on' : ''} onClick={() => setBlockOnly(true)}>Block range
                                only
                            </button>
                        </div>
                        <span className="xs mu">Alerts not yet in a case, grouped by the rule that fired. A payment that fired two rules appears under both.</span>
                    </div>
                    <div className="row" style={{gap: 12}}>
                        {RULES.map((r) => (
                            <button key={r} className={`tile ${r === rule ? 'sel' : ''}`} onClick={() => setRule(r)}
                                    aria-pressed={r === rule}>
                                <span className="n">{groups[r].length}</span>
                                <span className="xs mu">{pretty(r)}</span>
                            </button>
                        ))}
                    </div>

                    <div className="row">
                        <div style={{flex: '0 1 600px', minWidth: 300, width: '100%'}}>
                            {members.length === 0 ? (
                                <Empty>{decisions.loading || overview.loading ? 'Loading…' : `No unlinked ${blockOnly ? 'blocked ' : ''}alerts for ${pretty(rule)}. Run this scenario on the Simulate page.`}</Empty>
                            ) : (
                                <Reg><Spider center={pretty(rule)} sub={blockOnly ? 'BLOCKED' : 'FLAGGED'}
                                             color={COLOR.amber} nodes={spiderNodes}/></Reg>
                            )}
                        </div>
                        <div className="g col" style={{flex: '1 1 420px'}}>
                            <div className="eb">{pretty(rule)} · {members.length} alerts</div>
                            {writable ? (
                                <div className="col" style={{gap: 12}}>
                                    <button className="btn p" disabled={busy || members.length === 0}
                                            onClick={() => void createFromGroup()}>Create one case from
                                        all {members.length} →
                                    </button>
                                    <div style={{display: 'flex', gap: 10, flexWrap: 'wrap'}}>
                                        <select className="in" style={{flex: '1 1 200px', width: 'auto'}}
                                                aria-label="Existing case" value={addTo}
                                                onChange={(e) => setAddTo(e.target.value)}>
                                            <option value="">Add all to an existing case…</option>
                                            {openCases.map((k) => <option key={k.id}
                                                                          value={k.id}>{k.caseReference} · {k.title.slice(0, 40)}</option>)}
                                        </select>
                                        <button className="btn" disabled={busy || !addTo || members.length === 0}
                                                onClick={() => void addGroupToCase()}>Add all
                                        </button>
                                    </div>
                                </div>
                            ) : (
                                <div className="note">Your role can read cases but not change them.</div>
                            )}
                            <div className="tbl-wrap" style={{maxHeight: 420, overflowY: 'auto'}}>
                                <table className="tbl">
                                    <thead>
                                    <tr>
                                        <th>Alert</th>
                                        <th>Payment</th>
                                        <th>Score</th>
                                        <th>Decision</th>
                                    </tr>
                                    </thead>
                                    <tbody>
                                    {members.slice(0, 60).map(({alert, dec}) => (
                                        <tr key={alert.id}>
                                            <td><b>#{alert.id}</b> <span className="xs mu">{alert.severity}</span></td>
                                            <td className="xs">{acct(dec.senderId)} → {acct(dec.receiverId)}
                                                <div className="mu">{fmtMoney(dec.amount)}</div>
                                            </td>
                                            <td><b>{dec.riskScore}</b></td>
                                            <td><Pill tone={decisionPill[dec.decision]}>{dec.decision}</Pill></td>
                                        </tr>
                                    ))}
                                    </tbody>
                                </table>
                            </div>
                        </div>
                    </div>
                </>
            )}

            {view === 'case' && (
                <div className="row">
                    <div style={{flex: '0 1 340px', minWidth: 280, width: '100%'}}>
                        <div style={{
                            display: 'flex',
                            justifyContent: 'space-between',
                            alignItems: 'center',
                            marginBottom: 8
                        }}>
                            <span className="eb">All cases</span>
                            {writable && <button className="btn sm-btn"
                                                 onClick={() => setShowForm((s) => !s)}>{showForm ? 'Cancel' : 'New case'}</button>}
                        </div>
                        {showForm && (
                            <form className="col" style={{marginBottom: 20}} onSubmit={(e) => void createCase(e)}>
                                {prefillAlert &&
                                    <div className="note ok">Alert #{prefillAlert} will be linked after the case is
                                        created.</div>}
                                <div className="field"><label htmlFor="ct">Title</label><input id="ct" className="in"
                                                                                               required maxLength={255}
                                                                                               value={title}
                                                                                               onChange={(e) => setTitle(e.target.value)}/>
                                </div>
                                <div className="field"><label htmlFor="cd">Description</label><textarea id="cd"
                                                                                                        className="in"
                                                                                                        rows={3}
                                                                                                        required
                                                                                                        value={description}
                                                                                                        onChange={(e) => setDescription(e.target.value)}/>
                                </div>
                                <div className="field">
                                    <label htmlFor="cp">Priority</label>
                                    <select id="cp" className="in" value={priority}
                                            onChange={(e) => setPriority(e.target.value as Severity)}>
                                        {(['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'] as Severity[]).map((p) => <option
                                            key={p}>{p}</option>)}
                                    </select>
                                </div>
                                <button className="btn p" disabled={busy} type="submit">Create case</button>
                            </form>
                        )}
                        <div className="list">
                            {overview.data && overview.data.cases.length === 0 &&
                                <Empty>No cases yet. Use the By rule tab to create one in a click.</Empty>}
                            {overview.data?.cases.map((k) => (
                                <button key={k.id} className={`item ${k.id === selectedId ? 'sel' : ''}`}
                                        onClick={() => {
                                            setSelectedId(k.id);
                                            setShowForm(false);
                                        }}>
                  <span className="grow">
                    <b>{k.caseReference}</b>
                    <div className="xs mu"
                         style={{overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap'}}>{k.title}</div>
                  </span>
                                    <Pill tone={severityPill[k.priority]}>{k.priority}</Pill>
                                    <Pill
                                        tone={k.status === 'CLOSED' ? 'gry' : k.status === 'INVESTIGATING' ? 'shd' : 'rev'}>{k.status}</Pill>
                                </button>
                            ))}
                        </div>
                    </div>

                    <div className="g col" style={{flex: '1 1 560px'}}>
                        {!c ? (
                            <Empty>{detail.loading ? 'Loading case…' : 'Select a case, or create one.'}</Empty>
                        ) : (
                            <>
                                <div style={{display: 'flex', gap: 26, flexWrap: 'wrap', alignItems: 'center'}}>
                                    <span className="xs mu">{c.caseReference}</span>
                                    {FLOW.map((s) => (
                                        <span key={s} className="xs" style={{
                                            display: 'flex',
                                            alignItems: 'center',
                                            gap: 8,
                                            color: s === c.status ? 'var(--text)' : 'var(--mu)'
                                        }}>
                      <i style={{
                          width: 9,
                          height: 9,
                          borderRadius: '50%',
                          border: `1px solid ${s === c.status ? COLOR.brand : '#5B6074'}`,
                          background: s === c.status ? COLOR.brand : 'transparent'
                      }}/>
                                            {s}
                    </span>
                                    ))}
                                    <span
                                        className="xs mu">assignee: {c.assignedTo ? `user #${c.assignedTo}` : 'unassigned'}</span>
                                </div>
                                <p className="mu sm" style={{margin: 0}}>{c.description}</p>

                                <Reg>{flowEdges.length > 0 ? <FlowGraph edges={flowEdges}/> :
                                    <Constellation alerts={linked} priority={c.priority}/>}</Reg>

                                <div>
                                    <div className="eb" style={{marginBottom: 6}}>Linked alerts · {linked.length}</div>
                                    <div className="list">
                                        {linked.length === 0 && <Empty>No alerts linked yet.</Empty>}
                                        {linked.map((a) => {
                                            const d = decisions.data?.get(a.decisionId);
                                            return (
                                                <div key={a.id} className="item" style={{cursor: 'default'}}>
                                                    <Iris score={d?.riskScore ?? SEV_SCORE[a.severity]} size={40}
                                                          color={severityColor[a.severity]} fontSize={11}/>
                                                    <span className="grow">
                            <b>Alert #{a.id}</b>
                            <div
                                className="xs mu">{d ? `${acct(d.senderId)} → ${acct(d.receiverId)} · ${fmtMoney(d.amount)}` : `decision #${a.decisionId}`}</div>
                          </span>
                                                    <Pill tone={severityPill[a.severity]}>{a.severity}</Pill>
                                                    <Pill tone={alertStatusPill[a.status]}>{a.status}</Pill>
                                                    {writable && !closed &&
                                                        <button className="btn sm-btn" disabled={busy}
                                                                onClick={() => void act(() => CasesApi.unlinkAlert(c.id, a.id))}>Unlink</button>}
                                                </div>
                                            );
                                        })}
                                    </div>
                                </div>

                                {writable && !closed && (
                                    <div className="row" style={{gap: 24}}>
                                        <div className="g col" style={{flex: '1 1 260px'}}>
                                            <div className="field">
                                                <label htmlFor="la">Link one alert</label>
                                                <select id="la" className="in" value={alertToLink}
                                                        onChange={(e) => setAlertToLink(e.target.value)}>
                                                    <option value="">Choose…</option>
                                                    {linkable.map((a) => <option key={a.id}
                                                                                 value={a.id}>#{a.id} · {a.severity} · {a.status}</option>)}
                                                </select>
                                            </div>
                                            <button className="btn" disabled={busy || !alertToLink}
                                                    onClick={() => void act(async () => {
                                                        await CasesApi.linkAlert(c.id, Number(alertToLink));
                                                        setAlertToLink('');
                                                    })}>Link alert
                                            </button>
                                        </div>
                                        <div className="g col" style={{flex: '1 1 260px'}}>
                                            <div className="field"><label htmlFor="as">Assign to user id</label><input
                                                id="as" className="in" inputMode="numeric" value={assignee}
                                                onChange={(e) => setAssignee(e.target.value)}/></div>
                                            <div style={{display: 'flex', gap: 10, flexWrap: 'wrap'}}>
                                                <button className="btn" disabled={busy || !Number(assignee)}
                                                        onClick={() => void act(() => CasesApi.assign(c.id, Number(assignee)))}>Assign
                                                </button>
                                                {user && <button className="btn" disabled={busy}
                                                                 onClick={() => void act(() => CasesApi.assign(c.id, user.id))}>Assign
                                                    to me</button>}
                                            </div>
                                        </div>
                                    </div>
                                )}

                                <div className="row" style={{gap: 36}}>
                                    <div className="g">
                                        <div className="eb" style={{marginBottom: 14}}>Timeline · append-only</div>
                                        <ol className="sp">
                                            {events.map((ev) => (
                                                <li key={ev.eventId}
                                                    className={ev.eventType === 'INVESTIGATION_NOTE' ? 'c' : ''}>
                                                    <div className="xs mu">{fmtDateTime(parseUtc(ev.createdAt))} · user
                                                        #{ev.actorId} · {ev.eventType}</div>
                                                    <div className="sm">{ev.description}</div>
                                                </li>
                                            ))}
                                        </ol>
                                    </div>
                                    {writable && (
                                        <div className="g col">
                                            {!closed ? (
                                                <>
                                                    <div className="field"><label htmlFor="nt">Investigation
                                                        note</label><textarea id="nt" className="in" rows={3}
                                                                              value={note}
                                                                              onChange={(e) => setNote(e.target.value)}/>
                                                    </div>
                                                    <button className="btn" disabled={busy || !note.trim()}
                                                            onClick={() => void act(async () => {
                                                                await CasesApi.addNote(c.id, note.trim());
                                                                setNote('');
                                                            })}>Add note
                                                    </button>
                                                    {c.status === 'OPEN' && <button className="btn p" disabled={busy}
                                                                                    onClick={() => void act(() => CasesApi.setStatus(c.id, 'INVESTIGATING'))}>Start
                                                        investigation →</button>}
                                                    <button className="btn d" disabled={busy}
                                                            onClick={() => void act(() => CasesApi.setStatus(c.id, 'CLOSED'))}>Close
                                                        case
                                                    </button>
                                                </>
                                            ) : (
                                                <div className="note">This case is closed. Closed cases cannot be
                                                    edited.</div>
                                            )}
                                        </div>
                                    )}
                                </div>
                                {!writable && <div className="note">Your role can read cases but not change them.</div>}
                            </>
                        )}
                    </div>
                </div>
            )}
        </>
    );
}
