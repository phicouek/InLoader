import React, { createContext, useContext, useEffect, useState } from 'react';
import Keycloak from 'keycloak-js';

interface KeycloakContextValue {
  keycloak: Keycloak;
  initialized: boolean;
}

const KeycloakContext = createContext<KeycloakContextValue | undefined>(undefined);

interface KeycloakProviderProps {
  keycloak: Keycloak;
  children: React.ReactNode;
  loadingComponent?: React.ReactNode;
}

export function KeycloakProvider({ keycloak, children, loadingComponent }: KeycloakProviderProps) {
  const [initialized, setInitialized] = useState(false);

  useEffect(() => {
    keycloak.init({ onLoad: 'login-required', checkLoginIframe: false })
      .then((authenticated) => {
        if (authenticated) {
          setInitialized(true);
        }
      })
      .catch((err) => {
        console.error('Keycloak init failed', err);
      });
  }, [keycloak]);

  if (!initialized) {
    return <>{loadingComponent ?? <div>Loading...</div>}</>;
  }

  return (
    <KeycloakContext.Provider value={{ keycloak, initialized }}>
      {children}
    </KeycloakContext.Provider>
  );
}

export function useKeycloak() {
  const ctx = useContext(KeycloakContext);
  if (!ctx) {
    throw new Error('useKeycloak must be used within a KeycloakProvider');
  }
  return ctx;
}
