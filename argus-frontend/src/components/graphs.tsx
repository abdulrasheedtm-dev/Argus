import {COLOR} from '../lib/decision';
import {fmtMoney} from '../lib/format';

const MONO = 'IBM Plex Mono, monospace';

export interface SpiderNode {
    id: number;
    color: string;
    r: number;
    title: string;
    label?: string
}

export function Spider({center, sub, color, nodes, limit = 54}: {
    center: string;
    sub: string;
    color: string;
    nodes: SpiderNode[];
    limit?: number
}) {
    const cx = 300;
    const cy = 300;
    const shown = nodes.slice(0, limit);
    const perRing = 18;
    const pos = shown.map((n, i) => {
        const ring = Math.floor(i / perRing);
        const inRing = Math.min(perRing, shown.length - ring * perRing);
        const ang = ((i % perRing) / inRing) * Math.PI * 2 - Math.PI / 2 + ring * 0.2;
        const radius = (shown.length <= perRing ? 170 : 110) + ring * 62;
        return {n, x: cx + radius * Math.cos(ang), y: cy + radius * Math.sin(ang)};
    });
    const showLabels = shown.length <= 20;
    return (
        <svg viewBox="0 0 600 600" role="img" aria-label={`${center}: ${nodes.length} members`}
             style={{width: '100%', maxWidth: 640, display: 'block'}}>
            {[110, 172, 234].map((r) => (
                <circle key={r} cx={cx} cy={cy} r={r} fill="none" stroke="#161926" strokeDasharray="1 5"/>
            ))}
            {pos.map(({n, x, y}) => (
                <line key={`l${n.id}`} x1={cx} y1={cy} x2={x} y2={y} stroke={n.color} strokeOpacity=".38"/>
            ))}
            {pos.map(({n, x, y}) => (
                <g key={n.id}>
                    <title>{n.title}</title>
                    <circle cx={x} cy={y} r={n.r + 5} fill="#06070B" stroke={n.color}/>
                    <circle cx={x} cy={y} r={Math.max(2.5, n.r / 2)} fill={n.color}/>
                    {showLabels && n.label && (
                        <text x={x} y={y + n.r + 19} textAnchor="middle" fill="#8A8F9E" fontFamily={MONO}
                              fontSize={11}>{n.label}</text>
                    )}
                </g>
            ))}
            <circle cx={cx} cy={cy} r={58} fill="none" stroke="#2B3040" strokeDasharray="1 4"/>
            <circle cx={cx} cy={cy} r={44} fill="#1A0B0A" stroke={color} strokeWidth={2}/>
            <text x={cx} y={cy + 9} textAnchor="middle" fontFamily="Instrument Serif, serif" fontSize={32}
                  fill="#ECE8DF">{nodes.length}</text>
            <text x={cx} y={cy + 26} textAnchor="middle" fill="#8A8F9E" fontFamily={MONO} fontSize={11}>{sub}</text>
            <text x={cx} y={34} textAnchor="middle" fill="#ECE8DF" fontFamily="Instrument Serif, serif"
                  fontSize={26}>{center}</text>
            {nodes.length > shown.length && (
                <text x={cx} y={582} textAnchor="middle" fill="#8A8F9E" fontFamily={MONO}
                      fontSize={11}>{`+${nodes.length - shown.length} more not drawn`}</text>
            )}
        </svg>
    );
}

export interface FlowEdge {
    from: string;
    to: string;
    amount: number;
    color: string
}

export function FlowGraph({edges, hub: focus}: { edges: FlowEdge[]; hub?: string }) {
    if (edges.length === 0) return null;

    const merged = new Map<string, { from: string; to: string; amount: number; count: number; color: string }>();
    for (const e of edges) {
        const k = `${e.from}>${e.to}`;
        const m = merged.get(k);
        if (m) {
            m.amount += e.amount;
            m.count += 1;
        } else merged.set(k, {from: e.from, to: e.to, amount: e.amount, count: 1, color: e.color});
    }
    const flows = [...merged.values()];

    const degree = new Map<string, number>();
    for (const f of flows) {
        degree.set(f.from, (degree.get(f.from) ?? 0) + 1);
        degree.set(f.to, (degree.get(f.to) ?? 0) + 1);
    }
    const hub = focus && degree.has(focus) ? focus : [...degree.entries()].sort((a, b) => b[1] - a[1])[0][0];

    const cap = 9;
    const inAll = [...new Set(flows.filter((f) => f.to === hub).map((f) => f.from))];
    const outAll = [...new Set(flows.filter((f) => f.from === hub && !inAll.includes(f.to)).map((f) => f.to))];
    const left = inAll.slice(0, cap);
    const right = outAll.slice(0, cap);
    const shown = new Set([hub, ...left, ...right]);
    const drawn = flows.filter((f) => (f.from === hub || f.to === hub) && shown.has(f.from) && shown.has(f.to));
    const hiddenNodes = inAll.length - left.length + (outAll.length - right.length);
    const elsewhere = edges.filter((e) => e.from !== hub && e.to !== hub).length;

    const rows = Math.max(left.length, right.length, 1);
    const W = 780;
    const H = Math.max(360, 70 + rows * 46);
    const top = 46;
    const bottom = H - 30;
    const cy = (top + bottom) / 2;
    const hx = W / 2;
    const lx = 118;
    const rx = W - 118;

    const P = new Map<string, { x: number; y: number }>([[hub, {x: hx, y: cy}]]);
    const column = (ids: string[], x: number) =>
        ids.forEach((id, i) => P.set(id, {
            x,
            y: ids.length === 1 ? cy : top + (i * (bottom - top)) / (ids.length - 1)
        }));
    column(left, lx);
    column(right, rx);

    const maxAmt = Math.max(...drawn.map((f) => f.amount), 1);
    const HUB_R = 46;
    const NODE_R = 12;

    return (
        <>
            <svg viewBox={`0 0 ${W} ${H}`} role="img"
                 aria-label={`Money flow around account ${hub}: ${inAll.length} senders in, ${outAll.length} recipients out`}
                 style={{width: '100%', display: 'block'}}>
                <defs>
                    <marker id="fa" markerUnits="userSpaceOnUse" markerWidth="9" markerHeight="9" refX="8" refY="4.5"
                            orient="auto">
                        <path d="M0 0L9 4.5 0 9z" fill={COLOR.cyan}/>
                    </marker>
                    <marker id="fb" markerUnits="userSpaceOnUse" markerWidth="9" markerHeight="9" refX="8" refY="4.5"
                            orient="auto">
                        <path d="M0 0L9 4.5 0 9z" fill={COLOR.ember}/>
                    </marker>
                </defs>
                <text x={lx} y={20} textAnchor="middle" fill="#8A8F9E" fontFamily={MONO}
                      fontSize={11}>{`${inAll.length} IN`}</text>
                <text x={rx} y={20} textAnchor="middle" fill="#8A8F9E" fontFamily={MONO}
                      fontSize={11}>{`${outAll.length} OUT`}</text>

                {drawn.map((f, i) => {
                    const a = {...P.get(f.from)!};
                    const b = {...P.get(f.to)!};
                    const out = f.from === hub;
                    const sameSide = drawn.filter((d) => (d.from === hub) === out);
                    const k = sameSide.indexOf(f);
                    const spread = (k - (sameSide.length - 1) / 2) * Math.min(7, 40 / Math.max(1, sameSide.length));
                    if (out) a.y += spread; else b.y += spread;
                    const dir = b.x > a.x ? 1 : -1;
                    const sx = a.x + dir * (f.from === hub ? HUB_R + 2 : NODE_R + 2);
                    const tx = b.x - dir * (f.to === hub ? HUB_R + 10 : NODE_R + 10);
                    const mid = (sx + tx) / 2;
                    const w = 1.2 + (f.amount / maxAmt) * 2.4;
                    return (
                        <g key={i}>
                            <path d={`M${sx} ${a.y}C${mid} ${a.y} ${mid} ${b.y} ${tx} ${b.y}`} fill="none"
                                  stroke={out ? COLOR.ember : f.color} strokeWidth={w} strokeOpacity={0.6}
                                  markerEnd={`url(#${out ? 'fb' : 'fa'})`}>
                                <title>{`#${f.from} → #${f.to} · ${fmtMoney(f.amount)}${f.count > 1 ? ` (${f.count} payments)` : ''}`}</title>
                            </path>
                            {f.count > 1 && (
                                <text x={mid} y={(a.y + b.y) / 2 - 8} textAnchor="middle" fill="#ECE8DF"
                                      stroke="#06070B" strokeWidth={4} paintOrder="stroke" fontFamily={MONO}
                                      fontSize={11}>{`×${f.count}`}</text>
                            )}
                        </g>
                    );
                })}

                {left.map((id) => {
                    const p = P.get(id)!;
                    return (
                        <g key={id}>
                            <circle cx={p.x} cy={p.y} r={NODE_R} fill="#06070B" stroke={COLOR.cyan}/>
                            <circle cx={p.x} cy={p.y} r={4} fill={COLOR.cyan}/>
                            <text x={p.x - 20} y={p.y + 4} textAnchor="end" fill="#8A8F9E" fontFamily={MONO}
                                  fontSize={11}>{`#${id}`}</text>
                        </g>
                    );
                })}
                {right.map((id) => {
                    const p = P.get(id)!;
                    return (
                        <g key={id}>
                            <circle cx={p.x} cy={p.y} r={NODE_R} fill="#06070B" stroke={COLOR.ember}/>
                            <circle cx={p.x} cy={p.y} r={4} fill={COLOR.ember}/>
                            <text x={p.x + 20} y={p.y + 4} textAnchor="start" fill="#FF8A70" fontFamily={MONO}
                                  fontSize={11}>{`#${id}`}</text>
                        </g>
                    );
                })}

                <circle cx={hx} cy={cy} r={HUB_R + 16} fill="none" stroke="#2B3040" strokeDasharray="1 5"/>
                <circle cx={hx} cy={cy} r={HUB_R} fill="#1A0B0A" stroke={COLOR.amber} strokeWidth={2}/>
                <text x={hx} y={cy + 2} textAnchor="middle" fontFamily="Instrument Serif, serif" fontSize={26}
                      fill="#ECE8DF">{`#${hub}`}</text>
                <text x={hx} y={cy + 20} textAnchor="middle" fill="#8A8F9E" fontFamily={MONO}
                      fontSize={11}>{`${inAll.length} in · ${outAll.length} out`}</text>
                <text x={hx} y={cy + HUB_R + 36} textAnchor="middle" fill="#8A8F9E" fontFamily={MONO}
                      fontSize={11}>{`${drawn.reduce((n, f) => n + f.count, 0)} payments`}</text>
            </svg>
            <div className="xs mu" style={{marginTop: 8}}>
                Each line is one pair of accounts. “×N” means N payments between that
                pair. {fmtMoney(edges.reduce((a, e) => a + e.amount, 0))} across {edges.length} flagged payments in this
                case.
                {hiddenNodes > 0 && ` ${hiddenNodes} more account${hiddenNodes === 1 ? '' : 's'} not drawn.`}
                {elsewhere > 0 && ` ${elsewhere} other payment${elsewhere === 1 ? '' : 's'} do not involve #${hub}.`}
            </div>
        </>
    );
}