import React from 'react';

export interface FormModalProps {
  open: boolean;
  title: string;
  onClose: () => void;
  onSubmit: (e: React.FormEvent) => void;
  children: React.ReactNode;
  error?: string;
}

export default function FormModal({ open, title, onClose, onSubmit, children, error }: FormModalProps) {
  if (!open) return null;

  return (
    <div
      style={{
        position: 'fixed',
        top: 0, left: 0, right: 0, bottom: 0,
        backgroundColor: 'rgba(0,0,0,0.5)',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        zIndex: 1000,
      }}
    >
      <div style={{
        backgroundColor: '#fff',
        padding: '24px',
        borderRadius: '8px',
        maxWidth: '500px',
        width: '100%',
      }}>
        <h3 style={{ marginTop: 0 }}>{title}</h3>
        <form onSubmit={onSubmit}>
          {error && (
            <div style={{ padding: '8px 12px', marginBottom: '12px', backgroundColor: '#fee', color: '#c00', borderRadius: '4px', fontSize: '14px' }}>
              {error}
            </div>
          )}
          {children}
          <div style={{ display: 'flex', gap: '12px', justifyContent: 'flex-end', marginTop: '20px' }}>
            <button type="button" onClick={onClose} style={{ padding: '8px 16px' }}>Cancel</button>
            <button
              type="submit"
              style={{
                padding: '8px 16px',
                backgroundColor: '#1a1a2e',
                color: '#fff',
                border: 'none',
                borderRadius: '4px',
              }}
            >
              Save
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
