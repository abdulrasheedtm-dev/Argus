import {Decisions} from '../api/endpoints';
import type {Decision, Page} from '../api/types';
import {useLoad} from './useLoad';

export async function fetchPages<T>(fn: (n: number, s: number) => Promise<Page<T>>, maxPages = 10): Promise<T[]> {
    const out: T[] = [];
    for (let p = 0; p < maxPages; p++) {
        const page = await fn(p, 100);
        out.push(...page.content);
        if (p + 1 >= page.totalPages) break;
    }
    return out;
}

export function useDecisionMap(maxPages = 10) {
    return useLoad(async () => {
        const list = await fetchPages<Decision>(Decisions.list, maxPages);
        return new Map<number, Decision>(list.map((d) => [d.id, d]));
    }, []);
}

import {Rules as RulesApi} from '../api/endpoints';
import type {Rule, RuleVersion} from '../api/types';

export async function loadActiveConfigs(): Promise<Record<string, Record<string, unknown>>> {
    const rules = await fetchPages<Rule>(RulesApi.list, 2);
    const versions = await fetchPages<RuleVersion>(RulesApi.versions, 5);
    const out: Record<string, Record<string, unknown>> = {};
    for (const r of rules) {
        const mine = versions.filter((v) => v.ruleCode === r.ruleCode).sort((a, b) => b.version - a.version);
        const active = mine.find((v) => v.version === r.activeVersion) ?? mine[0];
        if (active) out[r.ruleCode] = active.configuration;
    }
    return out;
}

export {numCfg} from './num';
