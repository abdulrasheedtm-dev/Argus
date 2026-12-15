import {createContext, useContext, useEffect, useMemo, useState, type ReactNode} from 'react';
import {Client} from '@stomp/stompjs';
import {WS_URL, ensureFreshToken, errMsg} from '../api/client';
import {Decisions} from '../api/endpoints';
import type {Decision, DecisionNotification, DecisionType} from '../api/types';
import {DEFAULT_BLOCK, DEFAULT_REVIEW} from '../lib/decision';
import {parseUtc} from '../lib/format';

export interface StreamEvent {
    decisionId: number;
    transactionId: string;
    decision: DecisionType;
    riskScore: number;
    triggeredRules: string[];
    senderId: string | null;
    receiverId: string | null;
    amount: number | null;
    at: number;
    transactionAt: number | null;
    live: boolean;
}

export type StreamStatus = 'connecting' | 'live' | 'offline';

interface StreamValue {
    events: StreamEvent[];
    status: StreamStatus;
    thresholds: { review: number; block: number };
    historyError: string | null;
    streamError: string | null;
    pinnedId: number | null;
    setPinnedId: (id: number | null) => void;
    followFlagged: boolean;
    setFollowFlagged: (v: boolean) => void;
}

const MAX_EVENTS = 400;
const Ctx = createContext<StreamValue | null>(null);

function merge(prev: StreamEvent[], incoming: StreamEvent[]): StreamEvent[] {
    const map = new Map<number, StreamEvent>();
    for (const e of prev) map.set(e.decisionId, e);
    for (const e of incoming) {
        const old = map.get(e.decisionId);
        map.set(
            e.decisionId,
            old ? {...old, ...e, live: old.live || e.live, transactionAt: e.transactionAt ?? old.transactionAt} : e,
        );
    }
    return [...map.values()].sort((a, b) => b.at - a.at).slice(0, MAX_EVENTS);
}

function fromDecision(d: Decision): StreamEvent {
    return {
        decisionId: d.id,
        transactionId: d.transactionId,
        decision: d.decision,
        riskScore: d.riskScore,
        triggeredRules: d.decisionReasons?.triggeredRules ?? [],
        senderId: d.senderId ?? null,
        receiverId: d.receiverId ?? null,
        amount: d.amount === null || d.amount === undefined ? null : Number(d.amount),
        at: parseUtc(d.decisionTimestamp),
        transactionAt: parseUtc(d.transactionTimestamp),
        live: false,
    };
}

function fromNotification(n: DecisionNotification): StreamEvent {
    const at = parseUtc(n.timestamp);
    return {
        decisionId: n.decisionId,
        transactionId: n.transactionId,
        decision: n.decision,
        riskScore: Math.round(Number(n.riskScore)),
        triggeredRules: n.triggeredRules ?? [],
        senderId: n.senderId ?? null,
        receiverId: n.receiverId ?? null,
        amount: n.amount === null || n.amount === undefined ? null : Number(n.amount),
        at: Number.isFinite(at) ? at : Date.now(),
        transactionAt: null,
        live: true,
    };
}

export function DecisionStreamProvider({children}: { children: ReactNode }) {
    const [events, setEvents] = useState<StreamEvent[]>([]);
    const [status, setStatus] = useState<StreamStatus>('connecting');
    const [thresholds, setThresholds] = useState({review: DEFAULT_REVIEW, block: DEFAULT_BLOCK});
    const [historyError, setHistoryError] = useState<string | null>(null);
    const [streamError, setStreamError] = useState<string | null>(null);
    const [pinnedId, setPinnedId] = useState<number | null>(() => {
        try {
            const v = sessionStorage.getItem('argus.pinned');
            return v ? Number(v) : null;
        } catch {
            return null;
        }
    });
    const [followFlagged, setFollowFlagged] = useState(false);
    useEffect(() => {
        try {
            if (pinnedId === null) sessionStorage.removeItem('argus.pinned');
            else sessionStorage.setItem('argus.pinned', String(pinnedId));
        } catch {
            /* storage unavailable: the pin still works for this page load */
        }
    }, [pinnedId]);

    // 1. Recent history over REST
    useEffect(() => {
        let alive = true;
        Decisions.list(0, 100)
            .then((page) => {
                if (!alive) return;
                setEvents((prev) => merge(prev, page.content.map(fromDecision)));
                const reasons = page.content[0]?.decisionReasons;
                if (reasons?.reviewThreshold && reasons?.blockThreshold) {
                    setThresholds({review: reasons.reviewThreshold, block: reasons.blockThreshold});
                }
            })
            .catch((e: unknown) => alive && setHistoryError(errMsg(e)));
        return () => {
            alive = false;
        };
    }, []);

    // 2. Live decisions over STOMP
    useEffect(() => {
        let disposed = false;
        const mark = (next: StreamStatus, reason: string | null) => {
            if (disposed) return;
            setStatus(next);
            setStreamError(reason);
        };
        console.info('[argus-ws] connecting to', WS_URL);

        const client = new Client({
            brokerURL: WS_URL,
            reconnectDelay: 4000,
            heartbeatIncoming: 0,
            heartbeatOutgoing: 0,
            beforeConnect: async (c) => {
                const token = await ensureFreshToken();
                if (!token) {
                    mark('offline', 'no valid access token, sign in again');
                    console.warn('[argus-ws] no access token available');
                }
                c.connectHeaders = token ? {Authorization: `Bearer ${token}`} : {};
                if (token) mark('connecting', null);
            },
            onConnect: () => {
                console.info('[argus-ws] connected, subscribing to /topic/decisions');
                mark('live', null);
                client.subscribe('/topic/decisions', (msg) => {
                    try {
                        const n = JSON.parse(msg.body) as DecisionNotification;
                        if (!disposed) setEvents((prev) => merge(prev, [fromNotification(n)]));
                    } catch {
                        console.warn('[argus-ws] ignored malformed frame', msg.body);
                    }
                });
            },
            onWebSocketError: () => {
                console.warn('[argus-ws] socket error, could not reach', WS_URL);
                mark('offline', `cannot open ${WS_URL}`);
            },
            onWebSocketClose: (evt: { code: number; reason: string }) => {
                console.warn('[argus-ws] socket closed', evt.code, evt.reason);
                mark('offline', `closed (code ${evt.code}${evt.reason ? `: ${evt.reason}` : ''})`);
            },
            onStompError: (frame: { headers: Record<string, string>; body: string }) => {
                const why = frame.headers['message'] ?? frame.body ?? 'STOMP error';
                console.warn('[argus-ws] STOMP error:', why);
                mark('offline', `server refused: ${why}`);
            },
        });
        client.activate();
        return () => {
            disposed = true;
            void client.deactivate();
        };
    }, []);

    const value = useMemo(
        () => ({
            events,
            status,
            thresholds,
            historyError,
            streamError,
            pinnedId,
            setPinnedId,
            followFlagged,
            setFollowFlagged
        }),
        [events, status, thresholds, historyError, streamError, pinnedId, followFlagged],
    );
    return <Ctx.Provider value={value}>{children}</Ctx.Provider>;
}

export function useStream(): StreamValue {
    const v = useContext(Ctx);
    if (!v) throw new Error('useStream must be used inside DecisionStreamProvider');
    return v;
}

export function useNow(ms = 1000): number {
    const [now, setNow] = useState(() => Date.now());
    useEffect(() => {
        const id = setInterval(() => setNow(Date.now()), ms);
        return () => clearInterval(id);
    }, [ms]);
    return now;
}
