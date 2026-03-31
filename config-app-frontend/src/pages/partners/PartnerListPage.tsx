import { useState, useEffect, useCallback } from 'react';
import apiClient from '../../api/client';
import DataTable from '../../components/common/DataTable';
import Pagination from '../../components/common/Pagination';
import StatusBadge from '../../components/common/StatusBadge';
import FormModal from '../../components/common/FormModal';
import type { Partner, Page } from '../../types/api';

export default function PartnerListPage() {
  const [partners, setPartners] = useState<Partner[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [activeFilter, setActiveFilter] = useState<boolean | undefined>(undefined);
  const [modalOpen, setModalOpen] = useState(false);
  const [editingPartner, setEditingPartner] = useState<Partner | null>(null);
  const [formData, setFormData] = useState({ partnerCode: '', name: '', active: true });
  const [error, setError] = useState('');

  const fetchPartners = useCallback(async () => {
    const params: Record<string, unknown> = { page, size: 20 };
    if (activeFilter !== undefined) params.active = activeFilter;
    const response = await apiClient.get<Page<Partner>>('/partners', { params });
    setPartners(response.data.content);
    setTotalPages(response.data.totalPages);
  }, [page, activeFilter]);

  useEffect(() => {
    fetchPartners();
  }, [fetchPartners]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    try {
      if (editingPartner) {
        await apiClient.put(`/partners/${editingPartner.id}`, formData);
      } else {
        await apiClient.post('/partners', formData);
      }
      setModalOpen(false);
      setEditingPartner(null);
      setFormData({ partnerCode: '', name: '', active: true });
      fetchPartners();
    } catch (err: unknown) {
      const error = err as { response?: { data?: { message?: string } } };
      setError(error.response?.data?.message || 'An error occurred');
    }
  };

  const openEdit = (partner: Partner) => {
    setEditingPartner(partner);
    setFormData({ partnerCode: partner.partnerCode, name: partner.name, active: partner.active ?? true });
    setModalOpen(true);
  };

  const openCreate = () => {
    setEditingPartner(null);
    setFormData({ partnerCode: '', name: '', active: true });
    setModalOpen(true);
  };

  const columns = [
    { key: 'partnerCode', header: 'Code' },
    { key: 'name', header: 'Name' },
    {
      key: 'active',
      header: 'Status',
      render: (partner: Partner) => <StatusBadge active={partner.active ?? false} />,
    },
    {
      key: 'actions',
      header: 'Actions',
      render: (partner: Partner) => (
        <button onClick={(e) => { e.stopPropagation(); openEdit(partner); }} style={{ padding: '4px 8px' }}>
          Edit
        </button>
      ),
    },
  ];

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '20px' }}>
        <h1>Partners</h1>
        <div style={{ display: 'flex', gap: '12px' }}>
          <select
            value={activeFilter === undefined ? '' : String(activeFilter)}
            onChange={(e) => {
              setActiveFilter(e.target.value === '' ? undefined : e.target.value === 'true');
              setPage(0);
            }}
            style={{ padding: '8px' }}
          >
            <option value="">All</option>
            <option value="true">Active</option>
            <option value="false">Inactive</option>
          </select>
          <button
            onClick={openCreate}
            style={{
              padding: '8px 16px',
              backgroundColor: '#1a1a2e',
              color: '#fff',
              border: 'none',
              borderRadius: '4px',
            }}
          >
            + New Partner
          </button>
        </div>
      </div>
      <DataTable columns={columns} data={partners} />
      <Pagination page={page} totalPages={totalPages} onPageChange={setPage} />

      <FormModal
        open={modalOpen}
        title={editingPartner ? 'Edit Partner' : 'New Partner'}
        onClose={() => setModalOpen(false)}
        onSubmit={handleSubmit}
      >
        {error && <p style={{ color: 'red' }}>{error}</p>}
        <div style={{ marginBottom: '16px' }}>
          <label style={{ display: 'block', marginBottom: '4px', fontWeight: 600 }}>Partner Code</label>
          <input
            type="text"
            value={formData.partnerCode}
            onChange={(e) => setFormData({ ...formData, partnerCode: e.target.value })}
            required
            maxLength={50}
            disabled={!!editingPartner}
            style={{ width: '100%', padding: '8px', boxSizing: 'border-box' }}
          />
        </div>
        <div style={{ marginBottom: '16px' }}>
          <label style={{ display: 'block', marginBottom: '4px', fontWeight: 600 }}>Name</label>
          <input
            type="text"
            value={formData.name}
            onChange={(e) => setFormData({ ...formData, name: e.target.value })}
            required
            maxLength={255}
            style={{ width: '100%', padding: '8px', boxSizing: 'border-box' }}
          />
        </div>
        <div style={{ marginBottom: '16px' }}>
          <label style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
            <input
              type="checkbox"
              checked={formData.active}
              onChange={(e) => setFormData({ ...formData, active: e.target.checked })}
            />
            Active
          </label>
        </div>
      </FormModal>
    </div>
  );
}
