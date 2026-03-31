import React from 'react';
import ReactDOM from 'react-dom/client';
import { KeycloakProvider } from './auth/KeycloakProvider';
import keycloak from './auth/keycloak';
import App from './App';

ReactDOM.createRoot(document.getElementById('root')!).render(
  <React.StrictMode>
    <KeycloakProvider
      keycloak={keycloak}
      loadingComponent={
        <div style={{ display: 'flex', justifyContent: 'center', alignItems: 'center', height: '100vh' }}>
          <p>Logowanie...</p>
        </div>
      }
    >
      <App />
    </KeycloakProvider>
  </React.StrictMode>,
);
