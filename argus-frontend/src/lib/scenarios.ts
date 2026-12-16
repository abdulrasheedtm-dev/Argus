import type {ScenarioConfig, ScenarioType} from '../api/types';
import {numCfg} from './num';

type Kind = 'int' | 'num' | 'text' | 'intlist';

export interface Field {
    key: string;
    label: string;
    kind: Kind
}

export type Cfgs = Record<string, Record<string, unknown>>;

export const FIELDS: Record<ScenarioType, Field[]> = {
    VELOCITY_BURST: [
        {key: 'sourceAccountId', label: 'Source account', kind: 'int'},
        {key: 'transactionCount', label: 'Payments', kind: 'int'},
        {key: 'intervalBetweenTransactionsMs', label: 'Gap between payments (ms)', kind: 'int'},
    ],
    FAN_OUT: [
        {key: 'sourceAccountId', label: 'Source account', kind: 'int'},
        {key: 'recipientIds', label: 'Recipient accounts (comma separated)', kind: 'intlist'},
    ],
    FAN_IN: [
        {key: 'sourceAccountIds', label: 'Sender accounts (comma separated)', kind: 'intlist'},
        {key: 'recipientId', label: 'Recipient account', kind: 'int'},
    ],
    STRUCTURING: [
        {key: 'sourceAccountId', label: 'Source account', kind: 'int'},
        {key: 'recipientId', label: 'Recipient account', kind: 'int'},
        {key: 'transactionCount', label: 'Payments', kind: 'int'},
        {key: 'targetCumulativeAmount', label: 'Total amount (₹)', kind: 'num'},
        {key: 'scenarioWindowMs', label: 'Spread over (ms)', kind: 'int'},
    ],
    NEW_PAYEE_HIGH_AMOUNT: [
        {key: 'sourceAccountId', label: 'Source account', kind: 'int'},
        {key: 'newRecipientId', label: 'New recipient', kind: 'int'},
        {key: 'amount', label: 'Amount (₹)', kind: 'num'},
    ],
    ACCOUNT_TAKEOVER: [
        {key: 'accountId', label: 'Account', kind: 'int'},
        {key: 'deviceId', label: 'Attacker device id', kind: 'int'},
        {key: 'ipAddress', label: 'Attacker IP address', kind: 'text'},
        {key: 'transactionAmount', label: 'Amount per payment (₹)', kind: 'num'},
        {key: 'transactionCount', label: 'Payments', kind: 'int'},
    ],
    FLAGGED_RECIPIENT: [
        {key: 'senderAccountId', label: 'Sender account', kind: 'int'},
        {key: 'flaggedRecipientId', label: 'Flagged recipient (1091–1100)', kind: 'int'},
        {key: 'amount', label: 'Amount (₹)', kind: 'num'},
    ],
};
export const TYPES = Object.keys(FIELDS) as ScenarioType[];
const POOL = Array.from({length: 90}, (_, i) => 1001 + i);

function shuffle<T>(xs: T[]): T[] {
    const a = [...xs];
    for (let i = a.length - 1; i > 0; i--) {
        const j = Math.floor(Math.random() * (i + 1));
        [a[i], a[j]] = [a[j], a[i]];
    }
    return a;
}

function pickAccounts(n: number, exclude: number[], used: Set<number>): number[] {
    const ok = POOL.filter((a) => !exclude.includes(a));
    const fresh = ok.filter((a) => !used.has(a));
    const chosen = shuffle(fresh.length >= n ? fresh : ok).slice(0, n);
    chosen.forEach((a) => used.add(a));
    if (used.size > 70) used.clear();
    return chosen;
}

const rnd = (lo: number, hi: number) => Math.floor(lo + Math.random() * (hi - lo + 1));

export function freshValues(type: ScenarioType, cfgs: Cfgs, used: Set<number>, typicalAmount: number | null): Record<string, string> {
    switch (type) {
        case 'VELOCITY_BURST': {
            const n = numCfg(cfgs.VELOCITY_BURST, 'maxTransactions', 5) + 3;
            return {
                sourceAccountId: String(pickAccounts(1, [], used)[0]),
                transactionCount: String(n),
                intervalBetweenTransactionsMs: '500'
            };
        }
        case 'FAN_OUT': {
            const n = numCfg(cfgs.FAN_OUT, 'maxRecipients', 5) + 2;
            const [src] = pickAccounts(1, [], used);
            return {sourceAccountId: String(src), recipientIds: pickAccounts(n, [src], used).join(',')};
        }
        case 'FAN_IN': {
            const n = numCfg(cfgs.FAN_IN, 'maxSenders', 5) + 2;
            const [dst] = pickAccounts(1, [], used);
            return {sourceAccountIds: pickAccounts(n, [dst], used).join(','), recipientId: String(dst)};
        }
        case 'STRUCTURING': {
            const lo = numCfg(cfgs.STRUCTURING, 'lowerLimit', 90000);
            const hi = numCfg(cfgs.STRUCTURING, 'upperLimit', 100000);
            const count = numCfg(cfgs.STRUCTURING, 'minCount', 3) + 1;
            const [src, dst] = pickAccounts(2, [], used);
            return {
                sourceAccountId: String(src),
                recipientId: String(dst),
                transactionCount: String(count),
                targetCumulativeAmount: String(Math.round(((lo + hi) / 2) * count)),
                scenarioWindowMs: '6000'
            };
        }
        case 'NEW_PAYEE_HIGH_AMOUNT': {
            const thr = numCfg(cfgs.NEW_PAYEE_HIGH_AMOUNT, 'amountThreshold', 10000);
            const [src, dst] = pickAccounts(2, [], used);
            return {sourceAccountId: String(src), newRecipientId: String(dst), amount: String(Math.round(thr * 1.5))};
        }
        case 'ACCOUNT_TAKEOVER': {
            const min = numCfg(cfgs.ACCOUNT_TAKEOVER, 'minAmount', 15000);
            return {
                accountId: String(pickAccounts(1, [], used)[0]),
                deviceId: String(rnd(9000, 99999)),
                ipAddress: `203.0.113.${rnd(2, 253)}`,
                transactionAmount: String(Math.round((min * 1.3) / 100) * 100),
                transactionCount: '3'
            };
        }
        case 'FLAGGED_RECIPIENT': {
            const raw = cfgs.FLAGGED_RECIPIENT?.flaggedRecipientIds;
            const ids = Array.isArray(raw) ? raw.filter((x): x is number => typeof x === 'number') : [1091];
            return {
                senderAccountId: String(pickAccounts(1, [], used)[0]),
                flaggedRecipientId: String(ids[rnd(0, Math.max(0, ids.length - 1))] ?? 1091),
                amount: String(typicalAmount ? Math.round(typicalAmount) : 5000)
            };
        }
    }
}

export function build(type: ScenarioType, vals: Record<string, string>): ScenarioConfig {
    const cfg: ScenarioConfig = {type};
    for (const f of FIELDS[type]) {
        const raw = (vals[`${type}.${f.key}`] ?? '').trim();
        if (f.kind === 'text') cfg[f.key] = raw;
        else if (f.kind === 'intlist') cfg[f.key] = raw.split(',').map((s) => Number(s.trim())).filter((n) => Number.isFinite(n) && n > 0);
        else cfg[f.key] = raw === '' ? null : Number(raw);
    }
    return cfg;
}

export function describe(type: ScenarioType, cfgs: Cfgs, review: number, block: number): {
    rule: string;
    effect: string
} {
    const c = cfgs[type];
    const score = numCfg(c, 'score', 0);
    const effect = !score ? '' : score >= block ? 'BLOCK on its own' : score >= review ? 'REVIEW on its own' : 'only ALLOW on its own (below the review line), it needs another rule to be flagged';
    const w = numCfg(c, 'windowSeconds', 0);
    const rule: Record<ScenarioType, string> = {
        VELOCITY_BURST: `fires from the ${numCfg(c, 'maxTransactions', 5)}th payment by one account within ${w}s`,
        FAN_OUT: `fires once one account has paid ${numCfg(c, 'maxRecipients', 5)} different recipients within ${w}s`,
        FAN_IN: `fires once one account has received from ${numCfg(c, 'maxSenders', 5)} different senders within ${w}s`,
        STRUCTURING: `fires when ${numCfg(c, 'minCount', 3)} payments from one account each land between ₹${numCfg(c, 'lowerLimit', 90000)} and ₹${numCfg(c, 'upperLimit', 100000)}`,
        NEW_PAYEE_HIGH_AMOUNT: `fires on the first payment between a pair of accounts when the amount is at least ₹${numCfg(c, 'amountThreshold', 10000)}. A repeat of the same pair within ${Math.round(w / 3600)} h does not fire`,
        ACCOUNT_TAKEOVER: `fires when a payment of at least ₹${numCfg(c, 'minAmount', 15000)} comes from a device or IP the account has not used within ${Math.round(w / 3600)} h. Only the first payment from the new device fires`,
        FLAGGED_RECIPIENT: 'fires whenever the recipient is on the flagged list',
    };
    return {rule: rule[type], effect: effect ? `${score} points: ${effect}` : ''};
}

