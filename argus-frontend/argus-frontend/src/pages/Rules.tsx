import { useEffect, useMemo, useState } from 'react';
import { errMsg } from '../api/client';
import { Rules as RulesApi } from '../api/endpoints';
import type { Rule, RuleVersion } from '../api/types';
import { can, useAuth } from '../auth/AuthContext';
import { Empty, ErrorNote, Hero, Pill } from '../components/ui';
import { fmtDateTime, parseUtc, pretty } from '../lib/format';
import { numCfg, useDecisionMap } from '../lib/data';
import { COLOR } from '../lib/decision';
import { useLoad } from '../lib/useLoad';

async function allVersions(): Promise<RuleVersion[]> {
  const out: RuleVersion[] = [];
  for (let page = 0; page < 5; page++) {
    const p = await RulesApi.versions(page, 100);
    out.push(...p.content);
    if (page + 1 >= p.totalPages) break;
  }
  return out;
}

function summary(cfg: Record<string, unknown>) {
  return ['score', 'severity', 'windowSeconds'].filter((k) => k in cfg).map((k) => `${k}=${String(cfg[k])}`).join(' · ');
}

export function Rules() {
  const { user } = useAuth();
  const writable = !!user && can.manageRules(user.role);
  const rules = useLoad(() => RulesApi.list(0, 100), []);
  const versions = useLoad(allVersions, []);
  const decisions = useDecisionMap(10);

  const [code, setCode] = useState<string | null>(null);
  const [text, setText] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [saved, setSaved] = useState<string | null>(null);

  const list: Rule[] = rules.data?.content ?? [];
  const rule = list.find((r) => r.ruleCode === code) ?? list[0] ?? null;
  const history = (versions.data ?? []).filter((v) => v.ruleCode === rule?.ruleCode).sort((a, b) => b.version - a.version);
  const active = history.find((v) => v.version === rule?.activeVersion) ?? history[0];

  const recent = useMemo(() => [...(decisions.data?.values() ?? [])], [decisions.data]);
  const review = recent[0]?.decisionReasons?.reviewThreshold ?? 40;
  const firedBy = (code: string) => recent.filter((d) => d.decisionReasons?.triggeredRules?.includes(code));
  const maxFired = Math.max(1, ...list.map((r) => firedBy(r.ruleCode).length));
  const myScore = numCfg(active?.configuration, 'score', 0);
  const mine = rule ? firedBy(rule.ruleCode) : [];
  const decisive = mine.filter((d) => d.riskScore >= review && d.riskScore - myScore < review).length;
  const redundant = mine.filter((d) => d.riskScore - myScore >= review).length;
  const quiet = mine.filter((d) => d.riskScore < review).length;

  useEffect(() => {
    if (active) setText(JSON.stringify(active.configuration, null, 2));
    setSaved(null);
    setError(null);
  }, [rule?.ruleCode, active?.id]);

  async function run(fn: () => Promise<unknown>, okMessage: string) {
    setBusy(true);
    setError(null);
    setSaved(null);
    try {
      await fn();
      setSaved(okMessage);
      rules.reload();
      versions.reload();
    } catch (e) {
      setError(errMsg(e));
    } finally {
      setBusy(false);
    }
  }

  function saveConfig() {
    if (!rule) return;
    let parsed: unknown;
    try {
      parsed = JSON.parse(text);
    } catch {
      setError('Configuration is not valid JSON.');
      return;
    }
    if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
      setError('Configuration must be a JSON object.');
      return;
    }
    void run(() => RulesApi.updateConfiguration(rule.ruleCode, parsed as Record<string, unknown>), 'Saved as a new version. It is active immediately.');
  }

  const lane = (enabled: boolean) => list.filter((r) => r.enabled === enabled);

  return (
    <>
      <Hero eyebrow="Rules · versioned, never edited" sub="Saving a change creates a new version. Disabling a rule removes it from every decision.">
        What is <i>watched.</i>
      </Hero>
      <ErrorNote message={rules.error ?? versions.error} onRetry={() => { rules.reload(); versions.reload(); }} />

      <div className="row" style={{ gap: 28 }}>
        {[true, false].map((on) => (
          <div key={String(on)} className="g" style={{ flex: '1 1 300px', borderTop: '1px solid #3A3F52', paddingTop: 14 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'baseline' }}>
              <span className="sf" style={{ fontSize: 34, fontStyle: 'italic' }}>{on ? 'Enabled' : 'Disabled'}</span>
              <span className="mu xs">{lane(on).length}</span>
            </div>
            <div className="list" style={{ marginTop: 12 }}>
              {lane(on).length === 0 && <Empty>None.</Empty>}
              {lane(on).map((r) => (
                <button key={r.id} className={`item ${r.ruleCode === rule?.ruleCode ? 'sel' : ''}`} onClick={() => setCode(r.ruleCode)}>
                  <span className="grow"><b>{pretty(r.ruleCode)}</b></span>
                  <span className="mu xs">{r.activeVersion ? `v${r.activeVersion}` : '—'}</span>
                </button>
              ))}
            </div>
          </div>
        ))}
      </div>

      {list.length > 0 && (
        <div className="row">
          <div className="g">
            <div className="eb" style={{ marginBottom: 8 }}>Rule activity · last {recent.length} decisions</div>
            {list.map((r) => {
              const n = firedBy(r.ruleCode).length;
              return (
                <button key={r.id} className="item" style={{ gap: 12 }} onClick={() => setCode(r.ruleCode)} aria-label={`${pretty(r.ruleCode)}: fired ${n} times`}>
                  <span style={{ width: 170, color: r.ruleCode === rule?.ruleCode ? COLOR.brand : undefined }}>{pretty(r.ruleCode)}</span>
                  <span className="bar grow"><i style={{ width: `${(n / maxFired) * 100}%`, background: r.enabled ? COLOR.amber : '#3A3F52' }} /></span>
                  <b style={{ width: 40, textAlign: 'right' }}>{n}</b>
                </button>
              );
            })}
          </div>
          {rule && (
            <div className="g">
              <div className="eb" style={{ marginBottom: 8 }}>What {pretty(rule.ruleCode)} changed</div>
              <div style={{ display: 'flex', gap: 28, flexWrap: 'wrap', alignItems: 'flex-end' }}>
                <div><div className="num" style={{ fontSize: 64 }}>{mine.length}</div><div className="xs mu">TIMES IT FIRED</div></div>
                <div><div className="num" style={{ fontSize: 64, color: COLOR.amber }}>{decisive}</div><div className="xs mu">ONLY REASON FLAGGED</div></div>
                <div><div className="num" style={{ fontSize: 64, color: COLOR.cyan }}>{redundant}</div><div className="xs mu">FLAGGED ANYWAY</div></div>
                <div><div className="num" style={{ fontSize: 64, color: '#8A8F9E' }}>{quiet}</div><div className="xs mu">STAYED BELOW {review}</div></div>
              </div>
              <div style={{ display: 'flex', height: 10, marginTop: 14, background: '#1A1D28' }}>
                <i style={{ flex: decisive, background: COLOR.amber }} /><i style={{ flex: redundant, background: COLOR.cyan, marginLeft: decisive && redundant ? 3 : 0 }} /><i style={{ flex: quiet, background: '#3A3F52', marginLeft: 3 }} />
              </div>
              <div className="xs mu" style={{ marginTop: 10 }}>
                “Only reason flagged” estimates how many payments would have been allowed without this rule (its {myScore} points taken off). Use it to judge whether a rule earns its place before you change or disable it.
              </div>
            </div>
          )}
        </div>
      )}

      {rule && (
        <div className="row">
          <div className="g col" style={{ flex: '1 1 480px' }}>
            <div style={{ display: 'flex', gap: 14, alignItems: 'baseline', flexWrap: 'wrap' }}>
              <span className="sf" style={{ fontSize: 44 }}>{pretty(rule.ruleCode)}</span>
              <Pill tone={rule.enabled ? 'alw' : 'gry'}>{rule.enabled ? 'ENABLED' : 'DISABLED'}</Pill>
              <span className="mu xs">active v{rule.activeVersion ?? '—'}</span>
            </div>
            <p className="mu sm" style={{ margin: 0 }}>{rule.description}</p>
            <div className="field">
              <label htmlFor="cfg">Configuration (JSON) · saving creates v{(history[0]?.version ?? 0) + 1}</label>
              <textarea id="cfg" className="in code" style={{ minHeight: 260, fontFamily: 'IBM Plex Mono, monospace' }} spellCheck={false} value={text} onChange={(e) => setText(e.target.value)} disabled={!writable} />
            </div>
            <ErrorNote message={error} />
            {saved && <div className="note ok">{saved}</div>}
            {writable ? (
              <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap' }}>
                <button className="btn p" disabled={busy} onClick={saveConfig}>Save as new version →</button>
                <button className={`btn ${rule.enabled ? 'd' : ''}`} disabled={busy} onClick={() => void run(() => RulesApi.setEnabled(rule.ruleCode, !rule.enabled), rule.enabled ? 'Rule disabled.' : 'Rule enabled.')}>
                  {rule.enabled ? 'Disable rule' : 'Enable rule'}
                </button>
              </div>
            ) : (
              <div className="note">Changing rules needs the RULE_MANAGER or ADMIN role.</div>
            )}
          </div>

          <div className="g" style={{ flex: '1 1 380px' }}>
            <div className="eb" style={{ marginBottom: 14 }}>Version history</div>
            <ol className="sp">
              {history.map((v) => (
                <li key={v.id} className={v.version === rule.activeVersion ? 'c' : 'm'}>
                  <div><b>v{v.version}</b> {v.version === rule.activeVersion && <Pill tone="shd">ACTIVE</Pill>}</div>
                  <div className="xs mu">{fmtDateTime(parseUtc(v.createdAt))} · by user #{v.createdBy}</div>
                  <div className="xs">{summary(v.configuration) || '—'}</div>
                </li>
              ))}
            </ol>
            {history.length === 0 && <Empty>{versions.loading ? 'Loading versions…' : 'No versions found.'}</Empty>}
          </div>
        </div>
      )}
    </>
  );
}
