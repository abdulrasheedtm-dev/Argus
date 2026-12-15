import {useEffect, useMemo, useRef, useState, type FormEvent} from 'react';
import {errMsg} from '../api/client';
import {Evaluation, GroundTruths} from '../api/endpoints';
import type {ActualOutcome, EvaluationRun, GroundTruth} from '../api/types';
import {can, useAuth} from '../auth/AuthContext';
import {Empty, ErrorNote, Hero, Pill, Reg} from '../components/ui';
import {COLOR} from '../lib/decision';
import {fetchPages, useDecisionMap} from '../lib/data';
import {fmtDateTime, fmtPct, parseUtc} from '../lib/format';
import {useLoad} from '../lib/useLoad';
import {useStream} from '../realtime/DecisionStream';

const COLS = 40;
const STEP = 14.8;
const MONO = 'IBM Plex Mono, monospace';

function DotMatrix({caught, missed}: { caught: number; missed: number }) {
    const total = caught + missed;
    const dots = Math.min(1000, total);
    const lit = total > 1000 ? Math.round((dots * caught) / total) : caught;
    const rows = Math.ceil(dots / COLS);
    return (
        <svg viewBox={`0 0 ${COLS * STEP + 6} ${rows * STEP + 6}`} role="img"
             aria-label={`${caught} of ${total} fraud events caught`} style={{width: '100%', display: 'block'}}>
            {Array.from({length: dots}, (_, i) => {
                const cx = 10 + (i % COLS) * STEP;
                const cy = 10 + Math.floor(i / COLS) * STEP;
                return i < lit ? <circle key={i} cx={cx} cy={cy} r={4} fill={COLOR.brand}/> :
                    <circle key={i} cx={cx} cy={cy} r={3.6} fill="none" stroke={COLOR.ember} strokeWidth={1.4}/>;
            })}
        </svg>
    );
}

function Big({value, label, note, color}: { value: string; label: string; note?: string; color?: string }) {
    return (
        <div style={{flex: '1 1 200px', borderTop: '1px solid #3A3F52', paddingTop: 12}}>
            <div className="num" style={{fontSize: 64, color}}>{value}</div>
            <div className="eb">{label}</div>
            {note && <div className="xs mu">{note}</div>}
        </div>
    );
}

/* ───── precision–recall sweep, computed from real decisions joined to their ground truth ───── */
interface Pt {
    t: number;
    precision: number;
    recall: number
}

function sweep(pairs: { score: number; fraud: boolean }[], extra: number[]): Pt[] {
    const fraud = pairs.filter((p) => p.fraud).length;
    if (fraud === 0) return [];
    const cuts = [...new Set([...Array.from({length: 21}, (_, i) => i * 5), ...extra])].sort((a, b) => a - b);
    const pts: Pt[] = [];
    for (const t of cuts) {
        let tp = 0;
        let fp = 0;
        for (const p of pairs) if (p.score >= t) (p.fraud ? tp++ : fp++);
        if (tp + fp === 0) continue;
        pts.push({t, precision: tp / (tp + fp), recall: tp / fraud});
    }
    return pts;
}

function PrChart({pts, review, block}: { pts: Pt[]; review: number; block: number }) {
    const X = (r: number) => 56 + r * 440;
    const Y = (p: number) => 250 - p * 220;
    const line = [...pts].sort((a, b) => a.recall - b.recall || b.precision - a.precision).map((p) => `${X(p.recall).toFixed(1)},${Y(p.precision).toFixed(1)}`).join(' ');
    const mark = (t: number, c: string, label: string) => {
        const p = pts.find((q) => q.t === t);
        if (!p) return null;
        return (
            <g key={label}>
                <circle cx={X(p.recall)} cy={Y(p.precision)} r={6} fill="#06070B" stroke={c} strokeWidth={2.4}/>
                <text x={X(p.recall) - 10} y={Y(p.precision) - 12} textAnchor="end" fill={c} fontFamily={MONO}
                      fontSize={11}>{label}</text>
            </g>
        );
    };
    return (
        <svg viewBox="0 0 540 300" role="img"
             aria-label="Precision against recall for every score cutoff, with the review and block thresholds marked"
             style={{width: '100%', display: 'block'}}>
            {[0, 0.25, 0.5, 0.75, 1].map((v) => (
                <g key={v}>
                    <line x1={56} y1={Y(v)} x2={496} y2={Y(v)} stroke="#161926"/>
                    <text x={48} y={Y(v) + 4} textAnchor="end" fill="#8A8F9E" fontFamily={MONO}
                          fontSize={11}>{Math.round(v * 100)}</text>
                    <text x={X(v)} y={270} textAnchor="middle" fill="#8A8F9E" fontFamily={MONO}
                          fontSize={11}>{Math.round(v * 100)}</text>
                </g>
            ))}
            <polygon points={`${X(0)},${Y(0)} ${line} ${X(1)},${Y(0)}`} fill={COLOR.brand} opacity={0.1}/>
            <polyline points={line} fill="none" stroke={COLOR.brand} strokeWidth={2.4}/>
            {pts.map((p) => <circle key={p.t} cx={X(p.recall)} cy={Y(p.precision)} r={2.5} fill={COLOR.brand}/>)}
            {mark(review, COLOR.amber, `REVIEW ≥ ${review}`)}
            {mark(block, COLOR.ember, `BLOCK ≥ ${block}`)}
            <text x={276} y={292} textAnchor="middle" fill="#8A8F9E" fontFamily={MONO} fontSize={11}>RECALL % →
                (precision % ↑)
            </text>
        </svg>
    );
}

function TrendChart({runs}: { runs: EvaluationRun[] }) {
    const done = runs.filter((r) => r.status === 'COMPLETED').slice().reverse();
    if (done.length < 2) return <Empty>Run at least two evaluations to see the trend.</Empty>;
    const X = (i: number) => 40 + (i / (done.length - 1)) * 440;
    const Y = (v: number) => 150 - v * 130;
    const series: [string, string, (r: EvaluationRun) => number | null][] = [
        ['Recall', COLOR.brand, (r) => r.recall],
        ['Precision', COLOR.mint, (r) => r.precisionScore],
        ['False alarms', COLOR.ember, (r) => r.falsePositiveRate],
    ];
    return (
        <>
            <svg viewBox="0 0 520 180" role="img"
                 aria-label="Recall, precision and false alarm rate across evaluation runs"
                 style={{width: '100%', display: 'block'}}>
                {[0, 0.5, 1].map((v) => (
                    <g key={v}>
                        <line x1={40} y1={Y(v)} x2={480} y2={Y(v)} stroke="#161926"/>
                        <text x={32} y={Y(v) + 4} textAnchor="end" fill="#8A8F9E" fontFamily={MONO}
                              fontSize={11}>{Math.round(v * 100)}</text>
                    </g>
                ))}
                {series.map(([name, color, get]) => {
                    const pts = done.map((r, i) => ({i, v: get(r)})).filter((p): p is {
                        i: number;
                        v: number
                    } => p.v !== null);
                    return (
                        <g key={name}>
                            <polyline points={pts.map((p) => `${X(p.i)},${Y(p.v)}`).join(' ')} fill="none"
                                      stroke={color} strokeWidth={2}/>
                            {pts.map((p) => <circle key={p.i} cx={X(p.i)} cy={Y(p.v)} r={3} fill={color}>
                                <title>{`${name}: ${(p.v * 100).toFixed(1)}%`}</title></circle>)}
                        </g>
                    );
                })}
            </svg>
            <div className="xs" style={{display: 'flex', gap: 20, flexWrap: 'wrap'}}>
                {series.map(([name, color]) => <span key={name} style={{color}}>● {name}</span>)}
                <span className="mu">oldest → newest run</span>
            </div>
        </>
    );
}

export function Proof() {
    const {user} = useAuth();
    const {thresholds} = useStream();
    const allowed = !!user && can.evaluate(user.role);
    const runs = useLoad(() => Evaluation.list(0, 20), []);
    const truths = useLoad(() => fetchPages<GroundTruth>(GroundTruths.list, 10), []);
    const decisions = useDecisionMap(10);

    const [decisionId, setDecisionId] = useState('');
    const [outcome, setOutcome] = useState<ActualOutcome>('FRAUD');
    const [source, setSource] = useState('MANUAL_REVIEW');
    const [notes, setNotes] = useState('');
    const [busy, setBusy] = useState(false);
    const [error, setError] = useState<string | null>(null);
    const [ok, setOk] = useState<string | null>(null);
    const timer = useRef<ReturnType<typeof setTimeout> | null>(null);
    const watching = useRef<number | null>(null);
    
    const flash = (text: string) => {
        if (timer.current) clearTimeout(timer.current);
        setOk(text);
        timer.current = setTimeout(() => setOk(null), 6000);
    };
    useEffect(() => () => {
        if (timer.current) clearTimeout(timer.current);
    }, []);

    const list = runs.data?.content ?? [];
    const latest: EvaluationRun | undefined = list.find((r) => r.status === 'COMPLETED');
    const fraud = latest ? latest.truePositives + latest.falseNegatives : 0;
    const running = list[0]?.status === 'RUNNING';

    // If a run was still going when we started it, announce the result once it finishes.
    useEffect(() => {
        const id = watching.current;
        if (id === null) return;
        const r = list.find((x) => x.id === id);
        if (r && r.status !== 'RUNNING') {
            watching.current = null;
            flash(r.status === 'COMPLETED' ? `Evaluation finished: recall ${fmtPct(r.recall)} across ${r.totalEvaluated} decisions.` : 'Evaluation failed.');
            truths.reload();
        }
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, [list]);

    const reloadRuns = runs.reload;
    useEffect(() => {
        if (!running) return;
        const id = setInterval(reloadRuns, 2000);
        return () => clearInterval(id);
    }, [running, reloadRuns]);

    const pairs = useMemo(() => {
        const dm = decisions.data;
        if (!dm || !truths.data) return [];
        return truths.data.flatMap((g) => {
            const d = dm.get(g.decisionId);
            return d ? [{score: d.riskScore, fraud: g.actualOutcome === 'FRAUD'}] : [];
        });
    }, [decisions.data, truths.data]);
    const pts = useMemo(() => sweep(pairs, [thresholds.review, thresholds.block]), [pairs, thresholds]);

    async function startRun() {
        setBusy(true);
        setError(null);
        setOk(null);
        if (timer.current) clearTimeout(timer.current);
        try {
            const stamp = new Date().toISOString().slice(0, 19).replace('T', ' ');
            const run = await Evaluation.create(`Run ${stamp}`);
            if (run.status === 'RUNNING') {
                watching.current = run.id;
                flash('Evaluation running…');
            } else if (run.status === 'COMPLETED') {
                flash(`Evaluation finished: recall ${fmtPct(run.recall)} across ${run.totalEvaluated} decisions.`);
            } else {
                setError('Evaluation failed.');
            }
            runs.reload();
            truths.reload();
        } catch (err) {
            setError(errMsg(err));
        } finally {
            setBusy(false);
        }
    }

    async function label(e: FormEvent) {
        e.preventDefault();
        setBusy(true);
        setError(null);
        setOk(null);
        try {
            await GroundTruths.create(Number(decisionId), outcome, source.trim(), notes.trim());
            flash(`Decision #${decisionId} labelled ${outcome}.`);
            setDecisionId('');
            setNotes('');
            truths.reload();
        } catch (err) {
            setError(errMsg(err));
        } finally {
            setBusy(false);
        }
    }

    return (
        <>
            <Hero
                eyebrow={latest ? `Proof · ${latest.runName} · ${latest.totalEvaluated} decisions with known outcomes` : 'Proof · evaluation against ground truth'}>
                {latest && fraud > 0 ? <><i>{latest.truePositives}</i> of {fraud} caught.</> : <>Does
                    it <i>work?</i></>}
            </Hero>

            <div style={{display: 'flex', gap: 16, alignItems: 'center', flexWrap: 'wrap'}}>
                {allowed ? (
                    <button className="btn p" disabled={busy || running}
                            onClick={() => void startRun()}>{running ? 'Evaluating…' : 'Run evaluation now →'}</button>
                ) : (
                    <span className="note">Your role can read evaluations but not start them.</span>
                )}
                <span className="xs mu">An evaluation scores every decision that has a known outcome so far. Run the simulator first, then evaluate.</span>
            </div>
            <ErrorNote message={error ?? runs.error ?? truths.error ?? decisions.error} onRetry={() => {
                runs.reload();
                truths.reload();
                decisions.reload();
            }}/>
            {ok && <div className="note ok">{ok}</div>}

            {!latest ? (
                <Empty>No completed evaluation yet. Run the simulator, then press “Run evaluation now”. The simulator
                    labels its own events as ground truth.</Empty>
            ) : (
                <>
                    <div className="row">
                        <div style={{flex: '1 1 600px', maxWidth: 640}}>
                            {fraud > 0 ? (
                                <>
                                    <Reg><DotMatrix caught={latest.truePositives} missed={latest.falseNegatives}/></Reg>
                                    <div className="xs mu"
                                         style={{marginTop: 12, display: 'flex', gap: 24, flexWrap: 'wrap'}}>
                                        <span style={{color: COLOR.brand}}>● {latest.truePositives} caught</span>
                                        <span style={{color: COLOR.ember}}>○ {latest.falseNegatives} missed</span>
                                        <span>EACH DOT = ONE FRAUD EVENT{fraud > 1000 ? ' (SCALED)' : ''}</span>
                                    </div>
                                </>
                            ) : (
                                <Empty>This run contains no fraud-labelled events.</Empty>
                            )}
                        </div>
                        <div className="g col" style={{flex: '1 1 320px'}}>
                            <Big value={fmtPct(latest.recall)} label="Recall"
                                 note="share of fraud that was caught · design target ≥ 85%" color={COLOR.mint}/>
                            <Big value={fmtPct(latest.falsePositiveRate, 2)} label="False alarms"
                                 note="share of legitimate payments flagged · design target < 1%" color={COLOR.mint}/>
                            <Big value={fmtPct(latest.precisionScore)} label="Precision"
                                 note={`${latest.falsePositives} false alarms among flagged`}/>
                            <Big value={fmtPct(latest.falseNegativeRate)} label="Missed fraud"
                                 note={`${latest.falseNegatives} events slipped through`}/>
                        </div>
                    </div>
                    <div className="row" style={{gap: 12}}>
                        {[
                            ['True positive', latest.truePositives, 'alw'], ['Missed fraud', latest.falseNegatives, 'rev'],
                            ['False alarm', latest.falsePositives, 'blk'], ['True negative', latest.trueNegatives, 'gry'],
                        ].map(([k, v, tone]) => (
                            <div key={String(k)} style={{flex: '1 1 180px', padding: 14}}
                                 className={`pill ${String(tone)}`}>
                                <div className="xs">{String(k).toUpperCase()}</div>
                                <div className="sf" style={{fontSize: 40}}>{String(v)}</div>
                            </div>
                        ))}
                    </div>
                </>
            )}

            <div className="row">
                <div className="g">
                    <div className="eb" style={{marginBottom: 8}}>Precision–recall · every score cutoff</div>
                    {pts.length >= 3 ? (
                        <>
                            <Reg><PrChart pts={pts} review={thresholds.review} block={thresholds.block}/></Reg>
                            <div className="xs mu" style={{marginTop: 10}}>
                                Each point is a cutoff: “flag everything scoring at or above this”. Built
                                from {pairs.length} recent decisions with a known outcome
                                ({pairs.filter((p) => p.fraud).length} fraud). Moving right catches more fraud and
                                lowers precision.
                            </div>
                        </>
                    ) : (
                        <Empty>{decisions.loading || truths.loading ? 'Loading…' : 'Not enough labelled decisions yet. Run a few simulator scenarios.'}</Empty>
                    )}
                </div>
                <div className="g">
                    <div className="eb" style={{marginBottom: 8}}>Runs over time</div>
                    <TrendChart runs={list}/>
                </div>
            </div>

            <div className="row">
                <div className="g col">
                    <div className="eb">Evaluation runs</div>
                    <div className="tbl-wrap">
                        <table className="tbl">
                            <thead>
                            <tr>
                                <th>Run</th>
                                <th>Status</th>
                                <th>Recall</th>
                                <th>TP / FN / FP / TN</th>
                            </tr>
                            </thead>
                            <tbody>
                            {list.map((r) => (
                                <tr key={r.id}>
                                    <td><b>{r.runName}</b>
                                        <div className="xs mu">{fmtDateTime(parseUtc(r.startedAt))}</div>
                                    </td>
                                    <td><Pill
                                        tone={r.status === 'COMPLETED' ? 'alw' : r.status === 'FAILED' ? 'blk' : 'shd'}>{r.status}</Pill>
                                    </td>
                                    <td>{fmtPct(r.recall)}</td>
                                    <td className="xs">{r.truePositives} / {r.falseNegatives} / {r.falsePositives} / {r.trueNegatives}</td>
                                </tr>
                            ))}
                            </tbody>
                        </table>
                    </div>
                    {runs.data && list.length === 0 && <Empty>No runs yet.</Empty>}
                </div>

                <div className="g col">
                    <div className="eb">Ground truth · label a decision</div>
                    {allowed ? (
                        <form className="col" style={{gap: 14}} onSubmit={(e) => void label(e)}>
                            <div className="row" style={{gap: 14}}>
                                <div className="field" style={{flex: '1 1 120px'}}><label htmlFor="gd">Decision
                                    id</label><input id="gd" className="in" inputMode="numeric" required
                                                     value={decisionId}
                                                     onChange={(e) => setDecisionId(e.target.value)}/></div>
                                <div className="field" style={{flex: '1 1 160px'}}>
                                    <label htmlFor="go">Actual outcome</label>
                                    <select id="go" className="in" value={outcome}
                                            onChange={(e) => setOutcome(e.target.value as ActualOutcome)}>
                                        <option>FRAUD</option>
                                        <option>LEGITIMATE</option>
                                    </select>
                                </div>
                            </div>
                            <div className="field"><label htmlFor="gs">Verification source</label><input id="gs"
                                                                                                         className="in"
                                                                                                         required
                                                                                                         maxLength={255}
                                                                                                         value={source}
                                                                                                         onChange={(e) => setSource(e.target.value)}/>
                            </div>
                            <div className="field"><label htmlFor="gn">Notes</label><input id="gn" className="in"
                                                                                           value={notes}
                                                                                           onChange={(e) => setNotes(e.target.value)}/>
                            </div>
                            <button className="btn" disabled={busy || !Number(decisionId)} type="submit">Save label
                            </button>
                        </form>
                    ) : (
                        <div className="note">Your role can read ground truth but not create it.</div>
                    )}
                    <div className="list">
                        {truths.data?.slice(0, 8).map((g) => (
                            <div key={g.id} className="item" style={{cursor: 'default'}}>
                                <b>Decision #{g.decisionId}</b>
                                <Pill tone={g.actualOutcome === 'FRAUD' ? 'blk' : 'alw'}>{g.actualOutcome}</Pill>
                                <span className="mu xs grow">{g.verificationSource}</span>
                                <span className="mu xs">{fmtDateTime(parseUtc(g.verifiedAt))}</span>
                            </div>
                        ))}
                    </div>
                </div>
            </div>
        </>
    );
}
