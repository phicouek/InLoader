import { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import apiClient from '../../api/client';
import RuleConditionEditor from '../../components/domain/RuleConditionEditor';
import OutcomeSelector from '../../components/domain/OutcomeSelector';
import TenantSelector from '../../components/domain/TenantSelector';
import type { RuleDetail, Parameter, ConditionRequest, OutcomeRequest, Page } from '../../types/api';

export default function RuleFormPage() {
  const { productId, ruleId } = useParams<{ productId: string; ruleId?: string }>();
  const navigate = useNavigate();
  const isEdit = Boolean(ruleId);

  const [name, setName] = useState('');
  const [priority, setPriority] = useState(1);
  const [active, setActive] = useState(true);
  const [effectiveFrom, setEffectiveFrom] = useState('');
  const [partnerId, setPartnerId] = useState<number | null>(null);
  const [conditions, setConditions] = useState<ConditionRequest[]>([]);
  const [outcome, setOutcome] = useState<OutcomeRequest | undefined>(undefined);
  const [parameters, setParameters] = useState<Parameter[]>([]);
  const [error, setError] = useState('');

  useEffect(() => {
    apiClient.get<Parameter[] | { content: Parameter[] }>(`/products/${productId}/parameters`)
      .then(res => {
        const data = res.data;
        setParameters(Array.isArray(data) ? data : data.content || []);
      })
      .catch(() => {
        apiClient.get<Page<Parameter>>('/parameters', { params: { size: 200 } })
          .then(res => setParameters(res.data.content));
      });
  }, [productId]);

  useEffect(() => {
    if (ruleId) {
      apiClient.get<RuleDetail>(`/products/${productId}/rules/${ruleId}`)
        .then(res => {
          const rule = res.data;
          setName(rule.name);
          setPriority(rule.priority);
          setActive(rule.active);
          setEffectiveFrom(rule.effectiveFrom || '');
          setPartnerId(rule.partnerId ?? null);
          setConditions(rule.conditions.map(c => ({
            parameterId: c.parameterId,
            conditionType: c.conditionType,
            exactValue: c.exactValue,
            rangeMin: c.rangeMin,
            rangeMax: c.rangeMax,
            rangeMinInclusive: c.rangeMinInclusive,
            rangeMaxInclusive: c.rangeMaxInclusive,
            valueList: c.valueList,
            booleanValue: c.booleanValue,
          })));
          if (rule.outcome) {
            setOutcome({ outcomeType: rule.outcome.outcomeType, value: rule.outcome.value });
          }
        });
    }
  }, [productId, ruleId]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');

    // Client-side validation
    if (!name.trim()) {
      setError('Rule name is required');
      return;
    }
    if (name.trim().length > 255) {
      setError('Rule name must be 255 characters or less');
      return;
    }
    if (priority < 1) {
      setError('Priority must be at least 1');
      return;
    }
    for (const c of conditions) {
      if (!c.conditionType) {
        setError('All conditions must have a type selected');
        return;
      }
      if (c.conditionType === 'RANGE') {
        if (c.rangeMin && c.rangeMax && Number(c.rangeMin) > Number(c.rangeMax)) {
          setError('Range minimum must be less than or equal to maximum');
          return;
        }
      }
    }
    if (outcome) {
      if (!outcome.outcomeType) {
        setError('Outcome type is required when outcome is enabled');
        return;
      }
      if ((outcome.outcomeType === 'FLAT' || outcome.outcomeType === 'PERCENTAGE') && outcome.value == null) {
        setError(`${outcome.outcomeType} outcome requires a value`);
        return;
      }
    }

    try {
      const payload = {
        name,
        priority,
        active,
        effectiveFrom: effectiveFrom || null,
        partnerId,
        conditions,
        outcome: outcome || null,
      };
      if (isEdit) {
        await apiClient.put(`/products/${productId}/rules/${ruleId}`, payload);
      } else {
        await apiClient.post(`/products/${productId}/rules`, payload);
      }
      navigate(`/products/${productId}/rules`);
    } catch (err: unknown) {
      const error = err as { response?: { data?: { message?: string } } };
      setError(error.response?.data?.message || 'An error occurred');
    }
  };

  return (
    <div style={{ maxWidth: '800px', margin: '0 auto' }}>
      <h1>{isEdit ? 'Edit Rule' : 'Create Rule'}</h1>
      {error && <div style={{ color: '#dc3545', marginBottom: '12px' }}>{error}</div>}
      <form onSubmit={handleSubmit}>
        <div style={{ display: 'grid', gap: '12px', marginBottom: '20px' }}>
          <div>
            <label style={{ display: 'block', marginBottom: '4px', fontWeight: 600 }}>Name</label>
            <input type="text" value={name} onChange={e => setName(e.target.value)} required
              style={{ width: '100%', padding: '8px', boxSizing: 'border-box' }} />
          </div>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '12px' }}>
            <div>
              <label style={{ display: 'block', marginBottom: '4px', fontWeight: 600 }}>Priority</label>
              <input type="number" value={priority} onChange={e => setPriority(Number(e.target.value))} min={1}
                style={{ width: '100%', padding: '8px', boxSizing: 'border-box' }} />
            </div>
            <div>
              <label style={{ display: 'block', marginBottom: '4px', fontWeight: 600 }}>Effective From</label>
              <input type="date" value={effectiveFrom} onChange={e => setEffectiveFrom(e.target.value)}
                style={{ width: '100%', padding: '8px', boxSizing: 'border-box' }} />
            </div>
          </div>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '12px' }}>
            <div>
              <label style={{ display: 'block', marginBottom: '4px', fontWeight: 600 }}>Partner</label>
              <TenantSelector value={partnerId} onChange={setPartnerId} />
            </div>
            <div style={{ display: 'flex', alignItems: 'center', gap: '8px', paddingTop: '24px' }}>
              <input type="checkbox" checked={active} onChange={e => setActive(e.target.checked)} id="activeCheck" />
              <label htmlFor="activeCheck">Active</label>
            </div>
          </div>
        </div>

        <RuleConditionEditor conditions={conditions} parameters={parameters} onChange={setConditions} />

        <OutcomeSelector outcome={outcome} onChange={setOutcome} />

        <div style={{ display: 'flex', gap: '12px', justifyContent: 'flex-end', marginTop: '20px' }}>
          <button type="button" onClick={() => navigate(`/products/${productId}/rules`)}
            style={{ padding: '8px 16px' }}>Cancel</button>
          <button type="submit"
            style={{ padding: '8px 16px', backgroundColor: '#1a1a2e', color: '#fff', border: 'none', borderRadius: '4px' }}>
            {isEdit ? 'Update' : 'Create'}
          </button>
        </div>
      </form>
    </div>
  );
}
