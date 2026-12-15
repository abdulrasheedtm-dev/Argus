import {COLOR, decisionColor} from '../lib/decision';
import {acct, fmtMoney, shortId} from '../lib/format';
import type {StreamEvent} from '../realtime/DecisionStream';

const C = 350;
const R = 296;
const INNER = 34;
const rr = (score: number) => R - ((R - INNER) * Math.max(0, Math.min(100, score))) / 100;

function minuteOf(ms: number) {
    const d = new Date(ms);
    return d.getMinutes() + d.getSeconds() / 60;
}

function pos(minute: number, score: number) {
    const a = ((minute * 6 - 90) * Math.PI) / 180;
    return {x: C + rr(score) * Math.cos(a), y: C + rr(score) * Math.sin(a)};
}

interface Props {
    events: StreamEvent[];
    now: number;
    activeId: number | null;
    pinned: boolean;
    onSelect: (decisionId: number) => void;
    review: number;
    block: number;
}

export function Radar({events, now, activeId, pinned, onSelect, review, block}: Props) {
    const nowMin = minuteOf(now);
    const visible = events.filter((e) => now - e.at >= 0 && now - e.at < 3_600_000);
    const hand = pos(nowMin, 0);

    const ticks = Array.from({length: 60}, (_, m) => {
        const a = ((m * 6 - 90) * Math.PI) / 180;
        const len = m % 5 === 0 ? 10 : 4;
        return {m, a, len};
    });

    return (
        <svg viewBox="0 0 700 700" role="img"
             aria-label="Radar of the last hour of decisions. Distance from the centre shows risk."
             style={{width: '100%', display: 'block'}}>
            <circle cx={C} cy={C} r={R} fill="#0A0B11" stroke="#2A2E3D"/>
            {[20, 60, 100].map((s) => (
                <circle key={s} cx={C} cy={C} r={rr(s)} fill="none" stroke="#161926"/>
            ))}
            {[
                {s: review, label: `REVIEW ≥ ${review}`, c: COLOR.amber},
                {s: block, label: `BLOCK ≥ ${block}`, c: COLOR.ember},
            ].map(({s, label, c}) => (
                <g key={label}>
                    <circle cx={C} cy={C} r={rr(s)} fill="none" stroke={c} strokeOpacity=".55" strokeDasharray="3 5"/>
                    <text x={C} y={C + rr(s) + 4} textAnchor="middle" fill={c} stroke="#0A0B11" strokeWidth={5}
                          paintOrder="stroke" fontFamily="IBM Plex Mono, monospace" fontSize={11}>
                        {label}
                    </text>
                </g>
            ))}
            {ticks.map(({m, a, len}) => (
                <g key={m}>
                    <line x1={C + R * Math.cos(a)} y1={C + R * Math.sin(a)} x2={C + (R - len) * Math.cos(a)}
                          y2={C + (R - len) * Math.sin(a)} stroke="#5B6074"/>
                    {m % 5 === 0 && (
                        <text x={C + (R + 22) * Math.cos(a)} y={C + (R + 22) * Math.sin(a) + 4} textAnchor="middle"
                              fill="#8A8F9E" fontFamily="IBM Plex Mono, monospace" fontSize={11}>
                            {`:${String(m).padStart(2, '0')}`}
                        </text>
                    )}
                </g>
            ))}
            {Array.from({length: 16}, (_, k) => {
                const p1 = pos(nowMin - k - 1, 0);
                const p2 = pos(nowMin - k, 0);
                return (
                    <path key={k} d={`M${C} ${C}L${p1.x} ${p1.y}A${R} ${R} 0 0 1 ${p2.x} ${p2.y}Z`} fill={COLOR.brand}
                          opacity={0.16 * (1 - k / 16)}/>
                );
            })}
            <line x1={C} y1={C} x2={hand.x} y2={hand.y} stroke={COLOR.brand} strokeWidth={1.5}/>

            {visible.map((e) => {
                const m = minuteOf(e.at);
                const {x, y} = pos(m, e.riskScore);
                const age = (((nowMin - m) % 60) + 60) % 60;
                const op = 1 - (age / 60) * 0.75;
                const color = decisionColor[e.decision];
                const sel = e.decisionId === activeId;
                return (
                    <g key={e.decisionId} opacity={op} onClick={() => onSelect(e.decisionId)}
                       style={{cursor: 'pointer'}}>
                        <title>{`${e.decision} ${e.riskScore} · ${e.transactionId}`}</title>
                        <circle cx={x} cy={y} r={11} fill="transparent"/>
                        {e.decision === 'BLOCK' &&
                            <circle cx={x} cy={y} r={11} fill="none" stroke={color} opacity={0.5}/>}
                        <circle cx={x} cy={y} r={e.decision === 'BLOCK' ? 5.5 : e.decision === 'REVIEW' ? 4.5 : 2.4}
                                fill={color} fillOpacity={e.decision === 'ALLOW' ? 0.65 : 1}/>
                        {sel && <circle cx={x} cy={y} r={14} fill="none" stroke={pinned ? '#ECE8DF' : COLOR.brand}
                                        strokeDasharray={pinned ? undefined : '3 3'}/>}
                    </g>
                );
            })}
            <circle cx={C} cy={C} r={30} fill="#1A0B0A" stroke={COLOR.ember}/>
            <text x={C} y={C + 4} textAnchor="middle" fill="#FF8A70" fontFamily="IBM Plex Mono, monospace"
                  fontSize={11}>
                BLOCK
            </text>
            {(() => {
                const a = visible.find((e) => e.decisionId === activeId);
                if (!a) return null;
                const {x, y} = pos(minuteOf(a.at), a.riskScore);
                // Point away from the centre when there is room, otherwise back toward it.
                const away = x >= C ? 1 : -1;
                const dir = (away === 1 ? 700 - x : x) >= 190 ? away : -away;
                const tip = x + dir * 17;
                const end = x + dir * 62;
                const col = pinned ? '#ECE8DF' : COLOR.brand;
                const anchor = dir === 1 ? 'start' : 'end';
                const halo = {stroke: '#0A0B11', strokeWidth: 5, paintOrder: 'stroke'} as const;
                return (
                    <g pointerEvents="none">
                        <line x1={tip + dir * 8} y1={y} x2={end} y2={y} stroke={col}/>
                        <polygon points={`${tip},${y} ${tip + dir * 9},${y - 4.5} ${tip + dir * 9},${y + 4.5}`}
                                 fill={col}/>
                        <text x={end + dir * 6} y={y - 3} textAnchor={anchor} fill={col}
                              fontFamily="IBM Plex Mono, monospace" fontSize={11.5} {...halo}>
                            {a.senderId ? `${acct(a.senderId)} → ${acct(a.receiverId)}` : shortId(a.transactionId)}
                        </text>
                        <text x={end + dir * 6} y={y + 11} textAnchor={anchor} fill="#8A8F9E"
                              fontFamily="IBM Plex Mono, monospace" fontSize={11} {...halo}>
                            {`${fmtMoney(a.amount)} · ${a.riskScore}`}
                        </text>
                    </g>
                );
            })()}
        </svg>
    );
}
