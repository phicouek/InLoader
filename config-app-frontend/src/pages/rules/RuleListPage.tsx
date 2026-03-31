import { useState, useEffect, useCallback } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import apiClient from '../../api/client';
import DataTable from '../../components/common/DataTable';
import Pagination from '../../components/common/Pagination';
import StatusBadge from '../../components/common/StatusBadge';
import TenantSelector from '../../components/domain/TenantSelector';

interface RuleSummary {
  id: number;
  name: string;
  priority: number;
  active: boolean;
  effectiveFrom?: string | null;
  partnerId?: number | null;
  version: number;
  productId: number;
  outcomeType?: string | null;
}

export default function RuleListPage() {
  const { productId } = useParams<{ productId: string }>();
  const navigate = useNavigate();
  const [rules, setRules] = useState<RuleSummary[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [partnerFilter, setPartnerFilter] = useState<number | null>(null);

  const fetchRules = useCallback(async () => {
    const params: Record<string, unknown> = { page, size: 20 };
    if (partnerFilter !== null) params.partnerId = partnerFilter;
    const response = await apiClient.get(`/products/${productId}/rules`, { params });
    setRules(response.data.content);
    setTotalPages(response.data.totalPages);
  }, [productId, page, partnerFilter]);

  useEffect(() => { fetchRules(); }, [fetchRules]);

  const handleDelete = async (ruleId: number) => {
    if (!confirm('Delete this rule?')) return;
    await apiClient.delete(`/products/${productId}/rules/${ruleId}`);
    fetchRules();
  };

  const columns = [
    { key: 'priority', header: 'Priority' },
    {
      key: 'name',
      header: 'Name',
      render: (rule: RuleSummary) => (
        <span>
          {rule.name}
          {rule.outcomeType === 'ELIMINATION' && (
            <span style={{
              marginLeft: '8px', padding: '2px 6px', backgroundColor: '#f8d7da',
              color: '#721c24', borderRadius: '4px', fontSize: '11px', fontWeight: 600,
            }}>ELIMINATION</span>
          )}
        </span>
      ),
    },
    {
      key: 'active',
      header: 'Status',
      render: (rule: RuleSummary) => <StatusBadge active={rule.active} />,
    },
    {
      key: 'effectiveFrom',
      header: 'Effective From',
      render: (rule: RuleSummary) => <span>{rule.effectiveFrom || '—'}</span>,
    },
    { key: 'version', header: 'Version' },
    {
      key: 'actions',
      header: 'Actions',
      render: (rule: RuleSummary) => (
        <div style={{ display: 'flex', gap: '8px' }}>
          <button onClick={(e) => { e.stopPropagation(); navigate(`/products/${productId}/rules/${rule.id}/edit`); }}
            style={{ padding: '4px 8px' }}>Edit</button>
          <button onClick={(e) => { e.stopPropagation(); navigate(`/products/${productId}/rules/${rule.id}/versions`); }}
            style={{ padding: '4px 8px' }}>History</button>
          <button onClick={(e) => { e.stopPropagation(); handleDelete(rule.id); }}
            style={{ padding: '4px 8px', color: '#dc3545' }}>Delete</button>
        </div>
      ),
    },
  ];

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '16px' }}>
        <h1>Rules for Product #{productId}</h1>
        <div style={{ display: 'flex', gap: '8px' }}>
          <button onClick={() => navigate(`/products/${productId}/rules/overview`)}
            style={{ padding: '8px 16px' }}>Overview</button>
          <button onClick={() => navigate(`/products/${productId}/rules/new`)}
            style={{ padding: '8px 16px', backgroundColor: '#1a1a2e', color: '#fff', border: 'none', borderRadius: '4px' }}>
            + New Rule
          </button>
        </div>
      </div>
      <div style={{ marginBottom: '12px' }}>
        <label style={{ marginRight: '8px' }}>Partner:</label>
        <TenantSelector value={partnerFilter} onChange={setPartnerFilter} />
      </div>
      <DataTable columns={columns} data={rules} />
      <Pagination page={page} totalPages={totalPages} onPageChange={setPage} />
    </div>
  );
}
