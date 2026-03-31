import { useState, useEffect, useCallback } from 'react';
import apiClient from '../../api/client';
import DataTable from '../../components/common/DataTable';
import Pagination from '../../components/common/Pagination';
import FormModal from '../../components/common/FormModal';
import type { Parameter, DataType, Page } from '../../types/api';

const DATA_TYPES: DataType[] = ['TEXT', 'NUMERIC', 'DATE', 'BOOLEAN'];

export default function ParameterListPage() {
  const [parameters, setParameters] = useState<Parameter[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [dataTypeFilter, setDataTypeFilter] = useState<string>('');
  const [modalOpen, setModalOpen] = useState(false);
  const [editingParam, setEditingParam] = useState<Parameter | null>(null);
  const [formData, setFormData] = useState({ parameterCode: '', displayName: '', dataType: 'TEXT' as DataType });
  const [error, setError] = useState('');

  const fetchParameters = useCallback(async () => {
    const params: Record<string, unknown> = { page, size: 20 };
    if (dataTypeFilter) params.dataType = dataTypeFilter;
    const response = await apiClient.get<Page<Parameter>>('/parameters', { params });
    setParameters(response.data.content);
    setTotalPages(response.data.totalPages);
  }, [page, dataTypeFilter]);

  useEffect(() => {
    fetchParameters();
  }, [fetchParameters]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    try {
      if (editingParam) {
        await apiClient.put(`/parameters/${editingParam.id}`, formData);
      } else {
        await apiClient.post('/parameters', formData);
      }
      setModalOpen(false);
      setEditingParam(null);
      setFormData({ parameterCode: '', displayName: '', dataType: 'TEXT' });
      fetchParameters();
    } catch (err: unknown) {
      const error = err as { response?: { data?: { message?: string } } };
      setError(error.response?.data?.message || 'An error occurred');
    }
  };

  const openEdit = (param: Parameter) => {
    setEditingParam(param);
    setFormData({ parameterCode: param.parameterCode, displayName: param.displayName, dataType: param.dataType });
    setModalOpen(true);
  };

  const openCreate = () => {
    setEditingParam(null);
    setFormData({ parameterCode: '', displayName: '', dataType: 'TEXT' });
    setModalOpen(true);
  };

  const columns = [
    { key: 'parameterCode', header: 'Code' },
    { key: 'displayName', header: 'Display Name' },
    { key: 'dataType', header: 'Data Type' },
    {
      key: 'actions',
      header: 'Actions',
      render: (param: Parameter) => (
        <button onClick={(e) => { e.stopPropagation(); openEdit(param); }} style={{ padding: '4px 8px' }}>
          Edit
        </button>
      ),
    },
  ];

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '16px' }}>
        <h1>Parameters</h1>
        <button onClick={openCreate} style={{ padding: '8px 16px' }}>+ New Parameter</button>
      </div>

      <div style={{ marginBottom: '16px' }}>
        <select value={dataTypeFilter} onChange={e => { setDataTypeFilter(e.target.value); setPage(0); }}>
          <option value="">All Data Types</option>
          {DATA_TYPES.map(dt => <option key={dt} value={dt}>{dt}</option>)}
        </select>
      </div>

      <DataTable columns={columns} data={parameters} />
      <Pagination page={page} totalPages={totalPages} onPageChange={setPage} />

      <FormModal open={modalOpen} title={editingParam ? 'Edit Parameter' : 'New Parameter'}
        onClose={() => setModalOpen(false)} onSubmit={handleSubmit} error={error}>
        <div style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
          <label>
            Parameter Code
            <input type="text" value={formData.parameterCode}
              onChange={e => setFormData({ ...formData, parameterCode: e.target.value })}
              required maxLength={50} disabled={!!editingParam} />
          </label>
          <label>
            Display Name
            <input type="text" value={formData.displayName}
              onChange={e => setFormData({ ...formData, displayName: e.target.value })}
              required maxLength={255} />
          </label>
          <label>
            Data Type
            <select value={formData.dataType}
              onChange={e => setFormData({ ...formData, dataType: e.target.value as DataType })}
              disabled={!!editingParam}>
              {DATA_TYPES.map(dt => <option key={dt} value={dt}>{dt}</option>)}
            </select>
          </label>
        </div>
      </FormModal>
    </div>
  );
}
