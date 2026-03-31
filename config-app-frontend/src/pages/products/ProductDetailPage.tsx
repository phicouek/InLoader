import { useState, useEffect, useCallback } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import apiClient from '../../api/client';
import DataTable from '../../components/common/DataTable';
import FormModal from '../../components/common/FormModal';
import StatusBadge from '../../components/common/StatusBadge';
import type { ProductDetail, Parameter, Page } from '../../types/api';

export default function ProductDetailPage() {
  const { productId } = useParams<{ productId: string }>();
  const navigate = useNavigate();
  const [product, setProduct] = useState<ProductDetail | null>(null);
  const [linkedParams, setLinkedParams] = useState<Parameter[]>([]);
  const [availableParams, setAvailableParams] = useState<Parameter[]>([]);
  const [linkModalOpen, setLinkModalOpen] = useState(false);
  const [selectedParamId, setSelectedParamId] = useState('');
  const [displayOrder, setDisplayOrder] = useState(0);
  const [editModalOpen, setEditModalOpen] = useState(false);
  const [formData, setFormData] = useState({ productCode: '', name: '', active: true, partnerId: '' as string });
  const [error, setError] = useState('');

  const fetchProduct = useCallback(async () => {
    if (!productId) return;
    const res = await apiClient.get<ProductDetail>(`/products/${productId}`);
    setProduct(res.data);
    setFormData({
      productCode: res.data.productCode,
      name: res.data.name,
      active: res.data.active ?? true,
      partnerId: res.data.partnerId ? String(res.data.partnerId) : '',
    });
  }, [productId]);

  const fetchLinkedParams = useCallback(async () => {
    if (!productId) return;
    const res = await apiClient.get<Parameter[]>(`/products/${productId}/parameters`);
    setLinkedParams(res.data);
  }, [productId]);

  const fetchAvailableParams = useCallback(async () => {
    const res = await apiClient.get<Page<Parameter>>('/parameters', { params: { size: 200 } });
    setAvailableParams(res.data.content);
  }, []);

  useEffect(() => {
    fetchProduct();
    fetchLinkedParams();
    fetchAvailableParams();
  }, [fetchProduct, fetchLinkedParams, fetchAvailableParams]);

  const handleLink = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    try {
      await apiClient.post(`/products/${productId}/parameters`, {
        parameterId: Number(selectedParamId),
        displayOrder,
      });
      setLinkModalOpen(false);
      setSelectedParamId('');
      setDisplayOrder(0);
      fetchLinkedParams();
    } catch (err: unknown) {
      const error = err as { response?: { data?: { message?: string } } };
      setError(error.response?.data?.message || 'An error occurred');
    }
  };

  const handleUnlink = async (parameterId: number) => {
    await apiClient.delete(`/products/${productId}/parameters/${parameterId}`);
    fetchLinkedParams();
  };

  const handleUpdate = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    try {
      await apiClient.put(`/products/${productId}`, {
        productCode: formData.productCode,
        name: formData.name,
        active: formData.active,
        partnerId: formData.partnerId ? Number(formData.partnerId) : null,
      });
      setEditModalOpen(false);
      fetchProduct();
    } catch (err: unknown) {
      const error = err as { response?: { data?: { message?: string } } };
      setError(error.response?.data?.message || 'An error occurred');
    }
  };

  const handleDelete = async () => {
    if (!confirm('Are you sure you want to delete this product?')) return;
    await apiClient.delete(`/products/${productId}`);
    navigate('/products');
  };

  if (!product) return <div>Loading...</div>;

  const unlinkedParams = availableParams.filter(
    ap => !linkedParams.some(lp => lp.id === ap.id)
  );

  const paramColumns = [
    { key: 'parameterCode', header: 'Code' },
    { key: 'displayName', header: 'Display Name' },
    { key: 'dataType', header: 'Data Type' },
    {
      key: 'actions',
      header: 'Actions',
      render: (param: Parameter) => (
        <button onClick={() => handleUnlink(param.id)} style={{ padding: '4px 8px', color: 'red' }}>
          Unlink
        </button>
      ),
    },
  ];

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '16px' }}>
        <div>
          <h1>{product.name}</h1>
          <p>Code: {product.productCode} | <StatusBadge active={product.active ?? false} />
            {product.partnerId ? ` | Partner #${product.partnerId}` : ' | Global'}</p>
        </div>
        <div style={{ display: 'flex', gap: '8px' }}>
          <button onClick={() => setEditModalOpen(true)} style={{ padding: '8px 16px' }}>Edit</button>
          <button onClick={handleDelete} style={{ padding: '8px 16px', color: 'red' }}>Delete</button>
          <button onClick={() => navigate(`/products/${productId}/rules`)} style={{ padding: '8px 16px' }}>
            View Rules ({product.ruleCount})
          </button>
        </div>
      </div>

      <div style={{ marginTop: '24px' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '12px' }}>
          <h2>Linked Parameters</h2>
          <button onClick={() => setLinkModalOpen(true)} style={{ padding: '8px 16px' }}
            disabled={unlinkedParams.length === 0}>
            + Link Parameter
          </button>
        </div>
        <DataTable columns={paramColumns} data={linkedParams} />
      </div>

      <FormModal open={linkModalOpen} title="Link Parameter" onClose={() => setLinkModalOpen(false)}
        onSubmit={handleLink} error={error}>
        <div style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
          <label>
            Parameter
            <select value={selectedParamId} onChange={e => setSelectedParamId(e.target.value)} required>
              <option value="">Select parameter...</option>
              {unlinkedParams.map(p => (
                <option key={p.id} value={p.id}>{p.parameterCode} - {p.displayName}</option>
              ))}
            </select>
          </label>
          <label>
            Display Order
            <input type="number" value={displayOrder} onChange={e => setDisplayOrder(Number(e.target.value))} min={0} />
          </label>
        </div>
      </FormModal>

      <FormModal open={editModalOpen} title="Edit Product" onClose={() => setEditModalOpen(false)}
        onSubmit={handleUpdate} error={error}>
        <div style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
          <label>
            Product Code
            <input type="text" value={formData.productCode} disabled />
          </label>
          <label>
            Name
            <input type="text" value={formData.name}
              onChange={e => setFormData({ ...formData, name: e.target.value })} required maxLength={255} />
          </label>
          <label style={{ display: 'flex', alignItems: 'center', gap: '8px' }}>
            <input type="checkbox" checked={formData.active}
              onChange={e => setFormData({ ...formData, active: e.target.checked })} />
            Active
          </label>
        </div>
      </FormModal>
    </div>
  );
}
