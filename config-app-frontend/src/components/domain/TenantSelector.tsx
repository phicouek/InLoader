import { useState, useEffect } from 'react';
import apiClient from '../../api/client';
import type { Partner, Page } from '../../types/api';

interface TenantSelectorProps {
  value?: number | null;
  onChange: (partnerId: number | null) => void;
  showGlobal?: boolean;
}

export default function TenantSelector({ value, onChange, showGlobal = true }: TenantSelectorProps) {
  const [partners, setPartners] = useState<Partner[]>([]);

  useEffect(() => {
    apiClient.get<Page<Partner>>('/partners', { params: { size: 200, active: true } })
      .then(res => setPartners(res.data.content));
  }, []);

  return (
    <select
      value={value ?? ''}
      onChange={e => onChange(e.target.value ? Number(e.target.value) : null)}
      style={{ padding: '6px', minWidth: '200px' }}
    >
      {showGlobal && <option value="">Global (All Partners)</option>}
      {partners.map(p => (
        <option key={p.id} value={p.id}>{p.name} ({p.partnerCode})</option>
      ))}
    </select>
  );
}
