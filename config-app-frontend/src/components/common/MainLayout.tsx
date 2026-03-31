import { Outlet, NavLink } from 'react-router-dom';
import { useKeycloak } from '../../auth/KeycloakProvider';

const navItems = [
  { to: '/partners', label: 'Partners' },
  { to: '/products', label: 'Products' },
  { to: '/parameters', label: 'Parameters' },
];

export default function MainLayout() {
  const { keycloak } = useKeycloak();

  return (
    <div style={{ display: 'flex', minHeight: '100vh' }}>
      <nav style={{
        width: '220px',
        backgroundColor: '#1a1a2e',
        color: '#fff',
        padding: '20px 0',
        display: 'flex',
        flexDirection: 'column',
      }}>
        <h2 style={{ padding: '0 20px', marginBottom: '30px', fontSize: '18px' }}>
          InLoader Config
        </h2>
        <ul style={{ listStyle: 'none', padding: 0, margin: 0, flex: 1 }}>
          {navItems.map((item) => (
            <li key={item.to}>
              <NavLink
                to={item.to}
                style={({ isActive }) => ({
                  display: 'block',
                  padding: '12px 20px',
                  color: isActive ? '#fff' : '#a0a0b0',
                  backgroundColor: isActive ? '#16213e' : 'transparent',
                  textDecoration: 'none',
                  borderLeft: isActive ? '3px solid #e94560' : '3px solid transparent',
                })}
              >
                {item.label}
              </NavLink>
            </li>
          ))}
        </ul>
        <div style={{ padding: '12px 20px', borderTop: '1px solid #2a2a4e', fontSize: '13px' }}>
          <div style={{ color: '#a0a0b0', marginBottom: '8px' }}>
            {keycloak.tokenParsed?.preferred_username ?? 'User'}
          </div>
          <button
            onClick={() => keycloak.logout({ redirectUri: window.location.origin })}
            style={{
              background: 'none', border: '1px solid #a0a0b0', color: '#a0a0b0',
              padding: '4px 12px', borderRadius: '4px', cursor: 'pointer', fontSize: '12px',
            }}
          >
            Wyloguj
          </button>
        </div>
      </nav>
      <main style={{ flex: 1, padding: '20px 30px', backgroundColor: '#f5f5f5' }}>
        <Outlet />
      </main>
    </div>
  );
}
