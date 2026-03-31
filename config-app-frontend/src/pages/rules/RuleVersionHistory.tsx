import { useState, useEffect, useCallback } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import apiClient from '../../api/client';

interface VersionEntry {
  id: number;
  versionNumber: number;
  changeType: string;
  changedBy: string;
  changedAt: string;
  snapshot: Record<string, unknown>;
}

export default function RuleVersionHistory() {
  const { productId, ruleId } = useParams<{ productId: string; ruleId: string }>();
  const navigate = useNavigate();
  const [versions, setVersions] = useState<VersionEntry[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [expandedVersion, setExpandedVersion] = useState<number | null>(null);
  const [loading, setLoading] = useState(true);
  const [rolling, setRolling] = useState(false);

  const fetchVersions = useCallback(async () => {
    try {
      setLoading(true);
      const res = await apiClient.get(
        `/products/${productId}/rules/${ruleId}/versions`,
        { params: { page, size: 20 } }
      );
      setVersions(res.data.content);
      setTotalPages(res.data.totalPages);
    } catch {
      // error loading
    } finally {
      setLoading(false);
    }
  }, [productId, ruleId, page]);

  useEffect(() => { fetchVersions(); }, [fetchVersions]);

  const handleRollback = async (targetVersion: number) => {
    if (!confirm(`Rollback rule to version ${targetVersion}?`)) return;
    try {
      setRolling(true);
      await apiClient.post(
        `/products/${productId}/rules/${ruleId}/rollback`,
        { targetVersion }
      );
      fetchVersions();
    } catch {
      alert('Rollback failed');
    } finally {
      setRolling(false);
    }
  };

  const toggleSnapshot = (versionNumber: number) => {
    setExpandedVersion(expandedVersion === versionNumber ? null : versionNumber);
  };

  const changeTypeColor = (type: string) => {
    switch (type) {
      case 'CREATE': return '#28a745';
      case 'UPDATE': return '#0d6efd';
      case 'DELETE': return '#dc3545';
      case 'ROLLBACK': return '#ffc107';
      default: return '#6c757d';
    }
  };

  if (loading) return <div><h1>Version History</h1><p>Loading...</p></div>;

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <h1>Version History</h1>
        <button onClick={() => navigate(`/products/${productId}/rules`)}>Back to Rules</button>
      </div>

      <table style={{ width: '100%', borderCollapse: 'collapse' }}>
        <thead>
          <tr>
            <th style={{ textAlign: 'left', padding: '0.5rem', borderBottom: '2px solid #ddd' }}>Version</th>
            <th style={{ textAlign: 'left', padding: '0.5rem', borderBottom: '2px solid #ddd' }}>Type</th>
            <th style={{ textAlign: 'left', padding: '0.5rem', borderBottom: '2px solid #ddd' }}>Changed By</th>
            <th style={{ textAlign: 'left', padding: '0.5rem', borderBottom: '2px solid #ddd' }}>Changed At</th>
            <th style={{ textAlign: 'left', padding: '0.5rem', borderBottom: '2px solid #ddd' }}>Actions</th>
          </tr>
        </thead>
        <tbody>
          {versions.map(v => (
            <>
              <tr key={v.id}>
                <td style={{ padding: '0.5rem', borderBottom: '1px solid #ddd' }}>v{v.versionNumber}</td>
                <td style={{ padding: '0.5rem', borderBottom: '1px solid #ddd' }}>
                  <span style={{ padding: '0.2rem 0.5rem', borderRadius: '3px', color: '#fff', background: changeTypeColor(v.changeType), fontSize: '0.85rem' }}>
                    {v.changeType}
                  </span>
                </td>
                <td style={{ padding: '0.5rem', borderBottom: '1px solid #ddd' }}>{v.changedBy}</td>
                <td style={{ padding: '0.5rem', borderBottom: '1px solid #ddd' }}>
                  {v.changedAt ? new Date(v.changedAt).toLocaleString() : '-'}
                </td>
                <td style={{ padding: '0.5rem', borderBottom: '1px solid #ddd' }}>
                  <button onClick={() => toggleSnapshot(v.versionNumber)}>
                    {expandedVersion === v.versionNumber ? 'Hide' : 'View'} Snapshot
                  </button>
                  {' '}
                  {v.changeType !== 'DELETE' && (
                    <button onClick={() => handleRollback(v.versionNumber)} disabled={rolling}>
                      Rollback
                    </button>
                  )}
                </td>
              </tr>
              {expandedVersion === v.versionNumber && (
                <tr key={`snap-${v.id}`}>
                  <td colSpan={5} style={{ padding: '0.5rem', background: '#f8f9fa', borderBottom: '1px solid #ddd' }}>
                    <pre style={{ margin: 0, whiteSpace: 'pre-wrap', fontSize: '0.85rem' }}>
                      {JSON.stringify(v.snapshot, null, 2)}
                    </pre>
                  </td>
                </tr>
              )}
            </>
          ))}
        </tbody>
      </table>

      {totalPages > 1 && (
        <div style={{ marginTop: '1rem', display: 'flex', gap: '0.5rem', justifyContent: 'center' }}>
          <button disabled={page === 0} onClick={() => setPage(p => p - 1)}>Previous</button>
          <span>Page {page + 1} of {totalPages}</span>
          <button disabled={page >= totalPages - 1} onClick={() => setPage(p => p + 1)}>Next</button>
        </div>
      )}
    </div>
  );
}
