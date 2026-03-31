import { useState, useEffect, useCallback } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import apiClient from '../../api/client';

interface RuleSummary {
  id: number;
  name: string;
  priority: number;
  active: boolean;
  conditionCount: number;
  outcomeType?: string | null;
}

interface Warning {
  type: string;
  message: string;
  ruleId?: number | null;
}

interface OverviewData {
  totalRules: number;
  rules: RuleSummary[];
  warnings: Warning[];
}

export default function RuleOverviewPage() {
  const { productId } = useParams<{ productId: string }>();
  const navigate = useNavigate();
  const [overview, setOverview] = useState<OverviewData | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const fetchOverview = useCallback(async () => {
    try {
      setLoading(true);
      const res = await apiClient.get(`/products/${productId}/rules/overview`);
      setOverview(res.data);
      setError(null);
    } catch {
      setError('Failed to load rule overview');
    } finally {
      setLoading(false);
    }
  }, [productId]);

  useEffect(() => { fetchOverview(); }, [fetchOverview]);

  if (loading) return <div><h1>Rule Overview</h1><p>Loading...</p></div>;
  if (error) return <div><h1>Rule Overview</h1><p style={{ color: 'red' }}>{error}</p></div>;
  if (!overview) return null;

  const warningsByType = (type: string) => overview.warnings.filter(w => w.type === type);

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <h1>Rule Overview</h1>
        <button onClick={() => navigate(`/products/${productId}/rules`)}>Back to Rules</button>
      </div>

      <div style={{ marginBottom: '1rem', padding: '1rem', background: '#f0f0f0', borderRadius: '4px' }}>
        <strong>Total Active Rules: {overview.totalRules}</strong>
      </div>

      {overview.warnings.length > 0 && (
        <div style={{ marginBottom: '1rem' }}>
          <h2>Validation Warnings ({overview.warnings.length})</h2>

          {warningsByType('MISSING_OUTCOME').length > 0 && (
            <div style={{ padding: '0.5rem', marginBottom: '0.5rem', background: '#fff3cd', border: '1px solid #ffc107', borderRadius: '4px' }}>
              <strong>Missing Outcomes</strong>
              <ul>
                {warningsByType('MISSING_OUTCOME').map((w, i) => (
                  <li key={`mo-${i}`}>{w.message}</li>
                ))}
              </ul>
            </div>
          )}

          {warningsByType('DUPLICATE_PRIORITY').length > 0 && (
            <div style={{ padding: '0.5rem', marginBottom: '0.5rem', background: '#f8d7da', border: '1px solid #dc3545', borderRadius: '4px' }}>
              <strong>Duplicate Priorities</strong>
              <ul>
                {warningsByType('DUPLICATE_PRIORITY').map((w, i) => (
                  <li key={`dp-${i}`}>{w.message}</li>
                ))}
              </ul>
            </div>
          )}

          {warningsByType('OVERLAP').length > 0 && (
            <div style={{ padding: '0.5rem', marginBottom: '0.5rem', background: '#cce5ff', border: '1px solid #0d6efd', borderRadius: '4px' }}>
              <strong>Overlapping Conditions</strong>
              <ul>
                {warningsByType('OVERLAP').map((w, i) => (
                  <li key={`ol-${i}`}>{w.message}</li>
                ))}
              </ul>
            </div>
          )}
        </div>
      )}

      {overview.warnings.length === 0 && (
        <div style={{ padding: '0.5rem', marginBottom: '1rem', background: '#d4edda', border: '1px solid #28a745', borderRadius: '4px' }}>
          No validation warnings found.
        </div>
      )}

      <h2>Rules</h2>
      <table style={{ width: '100%', borderCollapse: 'collapse' }}>
        <thead>
          <tr>
            <th style={{ textAlign: 'left', padding: '0.5rem', borderBottom: '2px solid #ddd' }}>Priority</th>
            <th style={{ textAlign: 'left', padding: '0.5rem', borderBottom: '2px solid #ddd' }}>Name</th>
            <th style={{ textAlign: 'left', padding: '0.5rem', borderBottom: '2px solid #ddd' }}>Active</th>
            <th style={{ textAlign: 'left', padding: '0.5rem', borderBottom: '2px solid #ddd' }}>Conditions</th>
            <th style={{ textAlign: 'left', padding: '0.5rem', borderBottom: '2px solid #ddd' }}>Outcome</th>
            <th style={{ textAlign: 'left', padding: '0.5rem', borderBottom: '2px solid #ddd' }}>Actions</th>
          </tr>
        </thead>
        <tbody>
          {overview.rules.map(rule => (
            <tr key={rule.id}>
              <td style={{ padding: '0.5rem', borderBottom: '1px solid #ddd' }}>{rule.priority}</td>
              <td style={{ padding: '0.5rem', borderBottom: '1px solid #ddd' }}>{rule.name}</td>
              <td style={{ padding: '0.5rem', borderBottom: '1px solid #ddd' }}>{rule.active ? 'Yes' : 'No'}</td>
              <td style={{ padding: '0.5rem', borderBottom: '1px solid #ddd' }}>{rule.conditionCount}</td>
              <td style={{ padding: '0.5rem', borderBottom: '1px solid #ddd' }}>
                {rule.outcomeType || <span style={{ color: '#dc3545' }}>None</span>}
              </td>
              <td style={{ padding: '0.5rem', borderBottom: '1px solid #ddd' }}>
                <button onClick={() => navigate(`/products/${productId}/rules/${rule.id}/edit`)}>Edit</button>
                {' '}
                <button onClick={() => navigate(`/products/${productId}/rules/${rule.id}/history`)}>History</button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
