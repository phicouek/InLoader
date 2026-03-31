import React from 'react';

interface Column<T> {
  key: string;
  header: string;
  render?: (item: T) => React.ReactNode;
}

interface DataTableProps<T> {
  columns: Column<T>[];
  data: T[];
  onRowClick?: (item: T) => void;
}

export default function DataTable<T extends object>({
  columns,
  data,
  onRowClick,
}: DataTableProps<T>) {
  return (
    <table style={{ width: '100%', borderCollapse: 'collapse', backgroundColor: '#fff' }}>
      <thead>
        <tr>
          {columns.map((col) => (
            <th
              key={col.key}
              style={{
                padding: '12px 16px',
                textAlign: 'left',
                borderBottom: '2px solid #e0e0e0',
                backgroundColor: '#fafafa',
                fontWeight: 600,
              }}
            >
              {col.header}
            </th>
          ))}
        </tr>
      </thead>
      <tbody>
        {data.map((item, index) => (
          <tr
            key={index}
            onClick={() => onRowClick?.(item)}
            style={{
              cursor: onRowClick ? 'pointer' : 'default',
              borderBottom: '1px solid #eee',
            }}
          >
            {columns.map((col) => (
              <td key={col.key} style={{ padding: '10px 16px' }}>
                {col.render ? col.render(item) : String((item as Record<string, unknown>)[col.key] ?? '')}
              </td>
            ))}
          </tr>
        ))}
        {data.length === 0 && (
          <tr>
            <td colSpan={columns.length} style={{ padding: '20px', textAlign: 'center', color: '#999' }}>
              No data available
            </td>
          </tr>
        )}
      </tbody>
    </table>
  );
}
