import React from 'react';
import type { ConditionRequest, ConditionType, Parameter } from '../../types/api';

interface RuleConditionEditorProps {
  conditions: ConditionRequest[];
  parameters: Parameter[];
  onChange: (conditions: ConditionRequest[]) => void;
}

const CONDITION_TYPES: ConditionType[] = ['EXACT', 'RANGE', 'VALUE_LIST', 'BOOLEAN'];

function emptyCondition(): ConditionRequest {
  return { parameterId: 0, conditionType: 'EXACT', exactValue: '' };
}

export default function RuleConditionEditor({ conditions, parameters, onChange }: RuleConditionEditorProps) {
  const updateCondition = (index: number, updates: Partial<ConditionRequest>) => {
    const updated = [...conditions];
    updated[index] = { ...updated[index], ...updates };
    onChange(updated);
  };

  const addCondition = () => {
    onChange([...conditions, emptyCondition()]);
  };

  const removeCondition = (index: number) => {
    onChange(conditions.filter((_, i) => i !== index));
  };

  const changeType = (index: number, conditionType: ConditionType) => {
    const base: ConditionRequest = {
      parameterId: conditions[index].parameterId,
      conditionType,
    };
    switch (conditionType) {
      case 'EXACT':
        base.exactValue = '';
        break;
      case 'RANGE':
        base.rangeMin = '';
        base.rangeMax = '';
        base.rangeMinInclusive = true;
        base.rangeMaxInclusive = true;
        break;
      case 'VALUE_LIST':
        base.valueList = [];
        break;
      case 'BOOLEAN':
        base.booleanValue = true;
        break;
    }
    const updated = [...conditions];
    updated[index] = base;
    onChange(updated);
  };

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '12px' }}>
        <h4 style={{ margin: 0 }}>Conditions</h4>
        <button type="button" onClick={addCondition}
          style={{ padding: '6px 12px', backgroundColor: '#1a1a2e', color: '#fff', border: 'none', borderRadius: '4px' }}>
          + Add Condition
        </button>
      </div>
      {conditions.map((condition, index) => (
        <div key={index} style={{ border: '1px solid #ddd', borderRadius: '4px', padding: '12px', marginBottom: '8px' }}>
          <div style={{ display: 'flex', gap: '8px', marginBottom: '8px' }}>
            <select
              value={condition.parameterId}
              onChange={e => updateCondition(index, { parameterId: Number(e.target.value) })}
              style={{ flex: 1, padding: '6px' }}
            >
              <option value={0}>Select Parameter</option>
              {parameters.map(p => (
                <option key={p.id} value={p.id}>{p.displayName} ({p.parameterCode})</option>
              ))}
            </select>
            <select
              value={condition.conditionType}
              onChange={e => changeType(index, e.target.value as ConditionType)}
              style={{ padding: '6px' }}
            >
              {CONDITION_TYPES.map(t => <option key={t} value={t}>{t}</option>)}
            </select>
            <button type="button" onClick={() => removeCondition(index)}
              style={{ padding: '6px 10px', backgroundColor: '#dc3545', color: '#fff', border: 'none', borderRadius: '4px' }}>
              ✕
            </button>
          </div>
          {renderFields(condition, index, updateCondition)}
        </div>
      ))}
      {conditions.length === 0 && (
        <p style={{ color: '#999', textAlign: 'center', padding: '12px' }}>No conditions added yet</p>
      )}
    </div>
  );
}

function renderFields(
  condition: ConditionRequest,
  index: number,
  updateCondition: (index: number, updates: Partial<ConditionRequest>) => void,
) {
  switch (condition.conditionType) {
    case 'EXACT':
      return (
        <input
          type="text"
          placeholder="Exact value"
          value={condition.exactValue || ''}
          onChange={e => updateCondition(index, { exactValue: e.target.value })}
          style={{ width: '100%', padding: '6px', boxSizing: 'border-box' }}
        />
      );
    case 'RANGE':
      return (
        <div style={{ display: 'flex', gap: '8px', alignItems: 'center' }}>
          <label style={{ display: 'flex', alignItems: 'center', gap: '4px' }}>
            <input type="checkbox" checked={condition.rangeMinInclusive ?? true}
              onChange={e => updateCondition(index, { rangeMinInclusive: e.target.checked })} />
            Incl
          </label>
          <input type="text" placeholder="Min" value={condition.rangeMin || ''}
            onChange={e => updateCondition(index, { rangeMin: e.target.value })}
            style={{ flex: 1, padding: '6px' }} />
          <span>to</span>
          <input type="text" placeholder="Max" value={condition.rangeMax || ''}
            onChange={e => updateCondition(index, { rangeMax: e.target.value })}
            style={{ flex: 1, padding: '6px' }} />
          <label style={{ display: 'flex', alignItems: 'center', gap: '4px' }}>
            <input type="checkbox" checked={condition.rangeMaxInclusive ?? true}
              onChange={e => updateCondition(index, { rangeMaxInclusive: e.target.checked })} />
            Incl
          </label>
        </div>
      );
    case 'VALUE_LIST':
      return (
        <ValueListInput
          values={condition.valueList || []}
          onChange={valueList => updateCondition(index, { valueList })}
        />
      );
    case 'BOOLEAN':
      return (
        <label style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
          <input type="checkbox" checked={condition.booleanValue ?? false}
            onChange={e => updateCondition(index, { booleanValue: e.target.checked })} />
          Expected: {condition.booleanValue ? 'TRUE' : 'FALSE'}
        </label>
      );
    default:
      return null;
  }
}

function ValueListInput({ values, onChange }: { values: string[]; onChange: (v: string[]) => void }) {
  const [input, setInput] = React.useState('');
  const add = () => {
    if (input.trim()) {
      onChange([...values, input.trim()]);
      setInput('');
    }
  };
  return (
    <div>
      <div style={{ display: 'flex', gap: '8px', marginBottom: '4px' }}>
        <input type="text" value={input} onChange={e => setInput(e.target.value)}
          onKeyDown={e => { if (e.key === 'Enter') { e.preventDefault(); add(); } }}
          placeholder="Add value" style={{ flex: 1, padding: '6px' }} />
        <button type="button" onClick={add} style={{ padding: '6px 12px' }}>Add</button>
      </div>
      <div style={{ display: 'flex', gap: '4px', flexWrap: 'wrap' }}>
        {values.map((v, i) => (
          <span key={i} style={{ padding: '2px 8px', backgroundColor: '#e0e0e0', borderRadius: '12px', fontSize: '13px' }}>
            {v}
            <button type="button" onClick={() => onChange(values.filter((_, j) => j !== i))}
              style={{ marginLeft: '4px', border: 'none', background: 'none', cursor: 'pointer', fontWeight: 'bold' }}>×</button>
          </span>
        ))}
      </div>
    </div>
  );
}
