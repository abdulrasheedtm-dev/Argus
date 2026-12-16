interface Props {
    score: number;
    size?: number;
    color: string;
    stroke?: number;
    fontSize?: number
}

export function Iris({score, size = 44, color, stroke = 4, fontSize = 13}: Props) {
    const R = size / 2;
    const r = R - stroke / 2 - 4;
    const c = 2 * Math.PI * r;
    const s = Math.max(0, Math.min(100, score));
    return (
        <svg width={size} height={size} viewBox={`0 0 ${size} ${size}`} role="img" aria-label={`Risk score ${s} of 100`}
             style={{flex: 'none'}}>
            <circle cx={R} cy={R} r={R - 1.2} fill="none" stroke="#2B3040" strokeDasharray="1 4"/>
            <circle cx={R} cy={R} r={r} fill="none" stroke="#1A1D28" strokeWidth={stroke}/>
            <circle
                cx={R} cy={R} r={r} fill="none" stroke={color} strokeWidth={stroke} strokeLinecap="round"
                strokeDasharray={`${(c * s) / 100} ${c}`} transform={`rotate(-90 ${R} ${R})`}
            />
            <text x={R} y={R + fontSize * 0.36} textAnchor="middle" fontFamily="IBM Plex Mono, monospace"
                  fontWeight={600} fontSize={fontSize} fill="#ECE8DF">
                {Math.round(s)}
            </text>
        </svg>
    );
}

export function EyeGlyph({size = 34}: { size?: number }) {
    return (
        <svg width={size} height={size} viewBox="0 0 32 32" aria-hidden="true">
            <path d="M2 16s5-9 14-9 14 9 14 9-5 9-14 9S2 16 2 16z" fill="none" stroke="#B7ABFF" strokeWidth="1.6"/>
            <circle cx="16" cy="16" r="6" fill="none" stroke="#B7ABFF" strokeDasharray="1 2.4"/>
            <circle cx="16" cy="16" r="3" fill="#FF5A3C"/>
        </svg>
    );
}
