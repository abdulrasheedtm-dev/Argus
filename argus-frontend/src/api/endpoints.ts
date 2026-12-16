import {api} from './client';
import type {
    ActualOutcome, Alert, AlertStatus, CaseDetail, CaseEvent, CaseStatus, CaseSummary,
    Decision, DecisionRuleResult, EvaluationRun, GroundTruth, LoginResponse, Page, Rule,
    RuleVersion, ScenarioConfig, Severity, SimulationStatus, CreatableRole,
} from './types';

interface RawPage<T> {
    content?: T[];
    totalElements?: number;
    totalPages?: number;
    number?: number;
    size?: number;
    page?: { totalElements?: number; totalPages?: number; number?: number; size?: number };
}

function normalize<T>(raw: RawPage<T>): Page<T> {
    const meta = raw.page ?? raw;
    const content = raw.content ?? [];
    return {
        content,
        totalElements: meta.totalElements ?? content.length,
        totalPages: meta.totalPages ?? 1,
        number: meta.number ?? 0,
        size: meta.size ?? content.length,
    };
}

async function getPage<T>(path: string, number = 0, size = 20): Promise<Page<T>> {
    return normalize(await api<RawPage<T>>(path, {query: {number, size}}));
}

export const Auth = {
    login: (email: string, password: string) =>
        api<LoginResponse>('/api/auth/v1/login', {method: 'POST', body: {email, password}, auth: false}),
    logout: (refreshToken: string) =>
        api<void>('/api/auth/v1/logout', {method: 'POST', body: {refreshToken}, auth: false}),
};

export const Decisions = {
    list: (number = 0, size = 100) => getPage<Decision>('/api/decisions/v1', number, size),
    ruleResults: (decisionId: number) =>
        getPage<DecisionRuleResult>(`/api/decisions/v1/${decisionId}/rule-results`, 0, 100),
};

export const Alerts = {
    list: (number = 0, size = 100) => getPage<Alert>('/api/alerts/v1', number, size),
    byStatus: (status: AlertStatus, number = 0, size = 100) =>
        getPage<Alert>(`/api/alerts/v1/status/${status}`, number, size),
    setStatus: (id: number, status: AlertStatus) =>
        api<Alert>(`/api/alerts/v1/${id}/status`, {method: 'PATCH', body: {status}}),
};

export const Cases = {
    list: (number = 0, size = 50) => getPage<CaseSummary>('/api/cases/v1', number, size),
    detail: (id: number) => api<CaseDetail>(`/api/cases/v1/${id}/details`),
    create: (title: string, description: string, priority: Severity) =>
        api<CaseSummary>('/api/cases/v1', {method: 'POST', body: {title, description, priority}}),
    assign: (id: number, userId: number) =>
        api<CaseSummary>(`/api/cases/v1/${id}/assignment`, {method: 'PATCH', body: {id: userId}}),
    setStatus: (id: number, status: CaseStatus) =>
        api<CaseSummary>(`/api/cases/v1/${id}/status`, {method: 'PATCH', body: {status}}),
    linkAlert: (id: number, alertId: number) =>
        api<CaseDetail>(`/api/cases/v1/${id}/alerts`, {method: 'POST', body: {alertId}}),
    unlinkAlert: (id: number, alertId: number) =>
        api<CaseDetail>(`/api/cases/v1/${id}/alerts/${alertId}`, {method: 'DELETE'}),
    addNote: (id: number, notes: string) =>
        api<CaseEvent>(`/api/cases/v1/${id}/notes`, {method: 'POST', body: {notes}}),
};

export const Rules = {
    list: (number = 0, size = 100) => getPage<Rule>('/api/rules/v1', number, size),
    versions: (number = 0, size = 100) => getPage<RuleVersion>('/api/rules/v1/versions', number, size),
    updateConfiguration: (ruleCode: string, configuration: Record<string, unknown>) =>
        api<number>(`/api/rules/v1/${encodeURIComponent(ruleCode)}/configuration`, {
            method: 'PUT',
            body: {configuration},
        }),
    setEnabled: (ruleCode: string, enabled: boolean) =>
        api<void>(`/api/rules/v1/${encodeURIComponent(ruleCode)}/status`, {method: 'PATCH', body: {enabled}}),
};

export const Evaluation = {
    list: (number = 0, size = 20) => getPage<EvaluationRun>('/api/evaluation-runs/v1', number, size),
    create: (runName: string) =>
        api<EvaluationRun>('/api/evaluation-runs/v1', {method: 'POST', body: {runName}}),
};

export const GroundTruths = {
    list: (number = 0, size = 20) => getPage<GroundTruth>('/api/ground-truth/v1', number, size),
    create: (decisionId: number, actualOutcome: ActualOutcome, verificationSource: string, notes?: string) =>
        api<GroundTruth>('/api/ground-truth/v1', {
            method: 'POST',
            body: {decisionId, actualOutcome, verificationSource, notes: notes || undefined},
        }),
};

export const Simulator = {
    start: (config: ScenarioConfig) =>
        api<void>('/api/simulator/v1/scenarios', {method: 'POST', body: config}),
    cancel: () => api<void>('/api/simulator/v1/cancel', {method: 'POST'}),
    status: () => api<SimulationStatus>('/api/simulator/v1/status'),
};

export const Users = {
    create: (email: string, password: string, role: CreatableRole) =>
        api<void>('/api/users/v1/user', {method: 'POST', body: {email, password, role}}),
};
