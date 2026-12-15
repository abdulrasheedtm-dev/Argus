export type DecisionType = 'ALLOW' | 'REVIEW' | 'BLOCK';
export type UserRole = 'ANALYST' | 'RULE_MANAGER' | 'ADMIN';
export type Severity = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
export type AlertStatus = 'OPEN' | 'INVESTIGATING' | 'RESOLVED';
export type CaseStatus = 'OPEN' | 'INVESTIGATING' | 'CLOSED';
export type CaseEventType =
    | 'CASE_CREATED' | 'CASE_ASSIGNED' | 'STATUS_CHANGED' | 'ALERT_LINKED'
    | 'ALERT_UNLINKED' | 'INVESTIGATION_NOTE' | 'CASE_CLOSED';
export type EvaluationStatus = 'RUNNING' | 'COMPLETED' | 'FAILED';
export type ActualOutcome = 'FRAUD' | 'LEGITIMATE';
export type SimulationStatus = 'IDLE' | 'RUNNING' | 'COMPLETED' | 'CANCELLED' | 'FAILED';

export interface Page<T> {
    content: T[];
    totalElements: number;
    totalPages: number;
    number: number;
    size: number;
}

export interface LoginResponse {
    email: string;
    accessToken: string;
    tokenType: string;
    refreshToken: string
}

export interface DecisionReasons {
    riskScore?: number;
    reviewThreshold?: number;
    blockThreshold?: number;
    triggeredRules?: string[];
    highestSeverity?: string | null;

    [key: string]: unknown;
}

export interface Decision {
    id: number;
    sourceSystem: string;
    transactionId: string;
    senderId: string;
    receiverId: string;
    amount: number;
    riskScore: number;
    decision: DecisionType;
    decisionReasons: DecisionReasons;
    transactionTimestamp: string;
    decisionTimestamp: string;
}

export interface DecisionRuleResult {
    decisionResultId: number;
    ruleVersionId: number;
    ruleCode: string;
    ruleVersion: number;
    triggered: boolean;
    contributionScore: number;
    evaluationDetails: Record<string, unknown>;
}

export interface DecisionNotification {
    transactionId: string;
    decisionId: number;
    decision: DecisionType;
    senderId: string;
    receiverId: string;
    amount: number;
    riskScore: number;
    triggeredRules: string[];
    timestamp: string;
}

export interface Alert {
    id: number;
    decisionId: number;
    severity: Severity;
    status: AlertStatus;
    createdAt: string;
    updatedAt: string;
}

export interface CaseSummary {
    id: number;
    caseReference: string;
    title: string;
    description: string;
    status: CaseStatus;
    priority: Severity;
    assignedTo: number | null;
    createdAt: string;
    updatedAt: string;
    closedAt: string | null;
}

export interface CaseEvent {
    eventId: number;
    actorId: number;
    eventType: CaseEventType;
    description: string;
    createdAt: string;
}

export interface CaseDetail {
    response: CaseSummary;
    alertResponses: Alert[];
    caseEventResponses: CaseEvent[];
}

export interface Rule {
    id: number;
    ruleCode: string;
    ruleName: string;
    description: string;
    enabled: boolean;
    activeVersion: number | null;
    createdAt: string;
    updatedAt: string;
}

export interface RuleVersion {
    id: number;
    ruleId: number;
    ruleCode: string;
    configuration: Record<string, unknown>;
    version: number;
    createdBy: number;
    createdAt: string;
}

export interface EvaluationRun {
    id: number;
    runName: string;
    startedByUserId: number;
    totalEvaluated: number;
    truePositives: number;
    trueNegatives: number;
    falsePositives: number;
    falseNegatives: number;
    precisionScore: number | null;
    recall: number | null;
    falsePositiveRate: number | null;
    falseNegativeRate: number | null;
    startedAt: string;
    completedAt: string | null;
    status: EvaluationStatus;
}

export interface GroundTruth {
    id: number;
    decisionId: number;
    actualOutcome: ActualOutcome;
    verifiedByUserId: number;
    verificationSource: string;
    notes: string | null;
    verifiedAt: string;
    createdAt: string;
}

export type CreatableRole = 'ANALYST' | 'RULE_MANAGER';

export type ScenarioType =
    | 'VELOCITY_BURST' | 'FAN_OUT' | 'FAN_IN' | 'STRUCTURING'
    | 'NEW_PAYEE_HIGH_AMOUNT' | 'ACCOUNT_TAKEOVER' | 'FLAGGED_RECIPIENT';
export type ScenarioConfig = { type: ScenarioType } & Record<string, unknown>;
