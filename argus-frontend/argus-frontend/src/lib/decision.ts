import type { AlertStatus, DecisionType, Severity } from '../api/types';

export const COLOR = {
  ember: '#FF5A3C',
  amber: '#F4B63F',
  mint: '#8FD3C6',
  brand: '#B7ABFF',
  cyan: '#6FD0F0',
};

export const decisionColor: Record<DecisionType, string> = {
  BLOCK: COLOR.ember,
  REVIEW: COLOR.amber,
  ALLOW: COLOR.mint,
};

export const severityColor: Record<Severity, string> = {
  LOW: COLOR.mint,
  MEDIUM: COLOR.amber,
  HIGH: '#FF8A4C',
  CRITICAL: COLOR.ember,
};

export const decisionPill: Record<DecisionType, string> = { BLOCK: 'blk', REVIEW: 'rev', ALLOW: 'alw' };
export const severityPill: Record<Severity, string> = { LOW: 'alw', MEDIUM: 'rev', HIGH: 'blk', CRITICAL: 'blk' };
export const alertStatusPill: Record<AlertStatus, string> = { OPEN: 'rev', INVESTIGATING: 'shd', RESOLVED: 'alw' };

export const DEFAULT_REVIEW = 40;
export const DEFAULT_BLOCK = 70;
