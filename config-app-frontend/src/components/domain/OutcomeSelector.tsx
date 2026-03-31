import type { OutcomeRequest, OutcomeType } from '../../types/api';

interface OutcomeSelectorProps {
  outcome?: OutcomeRequest;
  onChange: (outcome: OutcomeRequest | undefined) => void;
}

const OUTCOME_TYPES: OutcomeType[] = ['FLAT', 'PERCENTAGE', 'ELIMINATION'];

export default function OutcomeSelector({ outcome, onChange }: OutcomeSelectorProps) {
  const enabled = outcome !== undefined;

  const toggle = () => {
    if (enabled) {
      onChange(undefined);
    } else {
      onChange({ outcomeType: 'FLAT', value: 0 });
    }
  };

  const updateType = (outcomeType: OutcomeType) => {
    if (outcomeType === 'ELIMINATION') {
      onChange({ outcomeType, value: null });
    } else {
      onChange({ outcomeType, value: outcome?.value ?? 0 });
    }
  };

  return (
    <div style={{ border: '1px solid #ddd', borderRadius: '4px', padding: '12px', marginTop: '16px' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '8px' }}>
        <h4 style={{ margin: 0 }}>Outcome</h4>
        <label style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
          <input type="checkbox" checked={enabled} onChange={toggle} />
          Attach outcome
        </label>
      </div>
      {enabled && outcome && (
        <div style={{ display: 'flex', gap: '12px', alignItems: 'center' }}>
          <select
            value={outcome.outcomeType}
            onChange={e => updateType(e.target.value as OutcomeType)}
            style={{ padding: '6px' }}
          >
            {OUTCOME_TYPES.map(t => <option key={t} value={t}>{t}</option>)}
          </select>
          {outcome.outcomeType !== 'ELIMINATION' && (
            <input
              type="number"
              step="0.01"
              value={outcome.value ?? 0}
              onChange={e => onChange({ ...outcome, value: parseFloat(e.target.value) || 0 })}
              placeholder={outcome.outcomeType === 'PERCENTAGE' ? 'Percentage (e.g. 15.0)' : 'Amount'}
              style={{ padding: '6px', flex: 1 }}
            />
          )}
          {outcome.outcomeType === 'ELIMINATION' && (
            <span style={{
              padding: '4px 8px', backgroundColor: '#f8d7da', color: '#721c24',
              borderRadius: '4px', fontSize: '13px', fontWeight: 600,
            }}>
              Risk will be eliminated
            </span>
          )}
        </div>
      )}
    </div>
  );
}
