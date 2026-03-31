import axios from 'axios';
import keycloak from '../auth/keycloak';

const apiClient = axios.create({
  baseURL: '/api/v1',
  headers: {
    'Content-Type': 'application/json',
  },
});

apiClient.interceptors.request.use((config) => {
  if (keycloak.token) {
    config.headers.Authorization = `Bearer ${keycloak.token}`;
  }
  return config;
});

apiClient.interceptors.response.use(
  (response) => response,
  async (error) => {
    if (error.response?.status === 401) {
      try {
        const refreshed = await keycloak.updateToken(30);
        if (refreshed && error.config) {
          error.config.headers.Authorization = `Bearer ${keycloak.token}`;
          return axios(error.config);
        }
      } catch {
        keycloak.login();
      }
    }
    return Promise.reject(error);
  }
);

export default apiClient;
