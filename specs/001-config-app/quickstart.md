# Quickstart — Config App

## Prerequisites

| Tool           | Version   | Install                                        |
| -------------- | --------- | ---------------------------------------------- |
| JDK            | 21 LTS    | `sdk install java 21-tem`                      |
| Maven          | 3.9+      | `sdk install maven`                            |
| Node.js        | 20 LTS    | `nvm install 20`                               |
| Docker         | 24+       | https://docs.docker.com/engine/install/        |
| Docker Compose | v2        | Bundled with Docker Desktop                    |

## 1 — Start infrastructure

```bash
cd deploy/docker
docker compose up -d postgres keycloak
```

This starts:

- **PostgreSQL 16** on `localhost:5432` (DB `inloader_config`, user `inloader`)
- **Keycloak 25** on `localhost:8180` (admin/admin)

## 2 — Run database migrations

```bash
cd config-app-backend
mvn liquibase:update -Dliquibase.url=jdbc:postgresql://localhost:5432/inloader_config \
  -Dliquibase.username=inloader -Dliquibase.password=inloader
```

## 3 — Start the backend

```bash
cd config-app-backend
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

The API starts on **http://localhost:8080/api/v1**.  
Swagger UI is available at **http://localhost:8080/swagger-ui.html**.

## 4 — Start the frontend

```bash
cd config-app-frontend
npm install
npm run dev
```

The UI starts on **http://localhost:5173** and proxies API requests to `localhost:8080`.

## 5 — Verify

```bash
# Health check
curl -s http://localhost:8080/actuator/health | jq .

# Get a token from Keycloak
TOKEN=$(curl -s -X POST http://localhost:8180/realms/inloader/protocol/openid-connect/token \
  -d "client_id=config-app" \
  -d "username=admin" \
  -d "password=admin" \
  -d "grant_type=password" | jq -r .access_token)

# List products
curl -s -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/v1/products | jq .
```

## 6 — Run tests

```bash
# Backend (unit + integration with Testcontainers)
cd config-app-backend
mvn verify

# Frontend (unit + component)
cd config-app-frontend
npm test

# E2E (requires backend + frontend running)
cd config-app-frontend
npx playwright test
```

## Project structure

```
config-app-backend/        Spring Boot 3.3 backend
  src/main/resources/
    db/changelog/          Liquibase changesets
    application.yml        Default config
    application-local.yml  Local profile overrides
config-app-frontend/       React 18 + Vite 5 SPA
  src/
    api/                   Generated OpenAPI client
    components/            Reusable UI components
    pages/                 Route-level pages
deploy/
  docker/                  Docker Compose for local dev
  k8s/                     Kubernetes manifests
  swarm/                   Docker Swarm stack files
specs/                     Spec Kit artifacts
```
