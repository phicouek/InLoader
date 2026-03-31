import { useState, useEffect, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import apiClient from '../../api/client';
import DataTable from '../../components/common/DataTable';
import Pagination from '../../components/common/Pagination';
import StatusBadge from '../../components/common/StatusBadge';
import FormModal from '../../components/common/FormModal';
import type { Product, Partner, Page } from '../../types/api';

export default function ProductListPage() {
  const navigate = useNavigate();
  const [products, setProducts] = useState<Product[]>([]);
  const [partners, setPartners] = useState<Partner[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [partnerFilter, setPartnerFilter] = useState<number | undefined>(undefined);
  const [activeFilter, setActiveFilter] = useState<boolean | undefined>(undefined);
  const [modalOpen, setModalOpen] = useState(false);
  const [editingProduct, setEditingProduct] = useState<Product | null>(null);
  const [formData, setFormData] = useState({ productCode: '', name: '', active: true, partnerId: '' as string });
  const [error, setError] = useState('');

  const fetchProducts = useCallback(async () => {
    const params: Record<string, unknown> = { page, size: 20 };
    if (partnerFilter !== undefined) params.partnerId = partnerFilter;
    if (activeFilter !== undefined) params.active = activeFilter;
    const response = await apiClient.get<Page<Product>>('/products', { params });
    setProducts(response.data.content);
    setTotalPages(response.data.totalPages);
  }, [page, partnerFilter, activeFilter]);

  useEffect(() => {
    apiClient.get<Page<Partner>>('/partners', { params: { size: 100 } })
      .then(res => setPartners(res.data.content));
  }, []);

  useEffect(() => {
    fetchProducts();
  }, [fetchProducts]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    try {
      const payload = {
        productCode: formData.productCode,
        name: formData.name,
        active: formData.active,
        partnerId: formData.partnerId ? Number(formData.partnerId) : null,
      };
      if (editingProduct) {
        await apiClient.put(`/products/${editingProduct.id}`, payload);
      } else {
        await apiClient.post('/products', payload);
      }
      setModalOpen(false);
      setEditingProduct(null);
      setFormData({ productCode: '', name: '', active: true, partnerId: '' });
      fetchProducts();
    } catch (err: unknown) {
      const error = err as { response?: { data?: { message?: string } } };
      setError(error.response?.data?.message || 'An error occurred');
    }
  };

  const openEdit = (product: Product) => {
    setEditingProduct(product);
    setFormData({
      productCode: product.productCode,
      name: product.name,
      active: product.active ?? true,
      partnerId: product.partnerId ? String(product.partnerId) : '',
    });
    setModalOpen(true);
  };

  const openCreate = () => {
    setEditingProduct(null);
    setFormData({ productCode: '', name: '', active: true, partnerId: '' });
    setModalOpen(true);
  };

  const columns = [
    { key: 'productCode', header: 'Code' },
    { key: 'name', header: 'Name' },
    {
      key: 'active',
      header: 'Status',
      render: (product: Product) => <StatusBadge active={product.active ?? false} />,
    },
    {
      key: 'partnerId',
      header: 'Partner',
      render: (product: Product) => {
        if (!product.partnerId) return <span>Global</span>;
        const partner = partners.find(p => p.id === product.partnerId);
        return <span>{partner?.name || `Partner #${product.partnerId}`}</span>;
      },
    },
    {
      key: 'actions',
      header: 'Actions',
      render: (product: Product) => (
        <div style={{ display: 'flex', gap: '4px' }}>
          <button onClick={(e) => { e.stopPropagation(); navigate(`/products/${product.id}`); }}
            style={{ padding: '4px 8px' }}>View</button>
          <button onClick={(e) => { e.stopPropagation(); openEdit(product); }}
            style={{ padding: '4px 8px' }}>Edit</button>
        </div>
      ),
    },
  ];

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '16px' }}>
        <h1>Products</h1>
        <button onClick={openCreate} style={{ padding: '8px 16px' }}>+ New Product</button>
      </div>

      <div style={{ display: 'flex', gap: '12px', marginBottom: '16px' }}>
        <select value={partnerFilter ?? ''} onChange={e => {
          setPartnerFilter(e.target.value ? Number(e.target.value) : undefined);
          setPage(0);
        }}>
          <option value="">All Partners</option>
          {partners.map(p => <option key={p.id} value={p.id}>{p.name}</option>)}
        </select>
        <select value={activeFilter === undefined ? '' : String(activeFilter)} onChange={e => {
          setActiveFilter(e.target.value === '' ? undefined : e.target.value === 'true');
          setPage(0);
        }}>
          <option value="">All Status</option>
          <option value="true">Active</option>
          <option value="false">Inactive</option>
        </select>
      </div>

      <DataTable columns={columns} data={products} onRowClick={(product) => navigate(`/products/${product.id}`)} />
      <Pagination page={page} totalPages={totalPages} onPageChange={setPage} />

      <FormModal open={modalOpen} title={editingProduct ? 'Edit Product' : 'New Product'}
        onClose={() => setModalOpen(false)} onSubmit={handleSubmit} error={error}>
        <div style={{ display: 'flex', flexDirection: 'column', gap: '12px' }}>
          <label>
            Product Code
            <input type="text" value={formData.productCode}
              onChange={e => setFormData({ ...formData, productCode: e.target.value })}
              required maxLength={50} disabled={!!editingProduct} />
          </label>
          <label>
            Name
            <input type="text" value={formData.name}
              onChange={e => setFormData({ ...formData, name: e.target.value })}
              required maxLength={255} />
          </label>
          <label>
            Partner
            <select value={formData.partnerId}
              onChange={e => setFormData({ ...formData, partnerId: e.target.value })}>
              <option value="">Global (no partner)</option>
              {partners.map(p => <option key={p.id} value={p.id}>{p.name}</option>)}
            </select>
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
