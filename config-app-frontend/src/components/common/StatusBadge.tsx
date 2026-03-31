interface StatusBadgeProps {
  active: boolean;
}

export default function StatusBadge({ active }: StatusBadgeProps) {
  return (
    <span
      style={{
        padding: '4px 8px',
        borderRadius: '4px',
        fontSize: '12px',
        fontWeight: 600,
        backgroundColor: active ? '#d4edda' : '#f8d7da',
        color: active ? '#155724' : '#721c24',
      }}
    >
      {active ? 'Active' : 'Inactive'}
    </span>
  );
}
