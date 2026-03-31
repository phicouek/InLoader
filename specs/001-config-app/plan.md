# Implementation Plan: Configuration Application for Quoting System

**Branch**: `001-config-app` | **Date**: 2026-03-31 | **Spec**: [spec.md](spec.md)
**Input**: Feature specification from `/specs/001-config-app/spec.md`

## Summary

Build a configuration application (backend REST API + frontend SPA) for managing
insurance quoting rules. The application allows administrators to define products,
parameters, rules with conditions (exact value, range, value list, boolean), and
outcomes (flat/percentage bonus-malus, elimination). Rules are evaluated cumulatively
in priority order. The system supports multi-tenancy with global fallback, full
rule versioning with rollback, and effective-date-based rule activation. Backend in
Java (Spring Boot), frontend in React/TypeScript, PostgreSQL with Liquibase
migrations, secured via Keycloak JWT + RBAC, containerized with Docker.

## Technical Context

**Language/Version**: Java 21 (LTS) for backend; TypeScript 5.x for frontend
**Primary Dependencies**: Spring Boot 3.3, Spring Data JPA, Spring Security (OAuth2 Resource Server), Liquibase, React 18, Vite, Axios, Keycloak
**Storage**: PostgreSQL 16
**Testing**: JUnit 5, Testcontainers, REST Assured (backend); Vitest, React Testing Library (frontend); Playwright (E2E)
**Target Platform**: Docker containers on Linux (Kubernetes / Docker Swarm / on-premise / GCP / Azure)
**Project Type**: Web application (frontend + backend)
**Performance Goals**: Config API p95 < 500ms for CRUD operations; rule overview for 50 rules < 2s
**Constraints**: Medium scale (100 products, 200 parameters, 5,000 rules); internal tool (not public-facing)
**Scale/Scope**: ~15 screens (CRUD views for products, parameters, rules, outcomes, partners, version history, rule overview)

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| # | Principle | Status | Evidence |
|---|-----------|--------|----------|
| I | API-First Design | ✅ PASS | OpenAPI 3.x spec will be created in contracts/ before implementation (Phase 1) |
| II | Test-Driven Development | ✅ PASS | JUnit 5 + Testcontainers + REST Assured for backend; Vitest + RTL for frontend; Playwright E2E; 80% unit coverage gate in CI |
| III | Performance & Horizontal Scalability | ✅ PASS | Config app is internal tool — performance targets defined (p95 < 500ms). Stateless backend design. Note: this principle primarily targets the main quoting API (separate feature) |
| IV | Containerized & Environment-Agnostic | ✅ PASS | Multi-stage Docker builds; env-var injection; K8s + Swarm manifests planned |
| V | Security by Design (JWT + RBAC) | ✅ PASS | Keycloak integration; JWT auth; RBAC with "admin"/"configurator" roles; OWASP scans in CI |
| VI | Database Change Management (Liquibase) | ✅ PASS | All schema changes via Liquibase changesets with rollback definitions; CI-integrated |
| VII | Component Architecture | ✅ PASS | Config app (frontend + backend) is a defined component; independent CI/CD pipeline; API contracts for inter-component communication |
| VIII | Java & Build Standards | ✅ PASS | Java 21 LTS; Maven with BOM-managed dependencies; static analysis (Checkstyle/SpotBugs) in CI |
| IX | Observability & Operational Readiness | ✅ PASS | Spring Boot Actuator (health/readiness/liveness); Micrometer metrics; structured JSON logging (Logback); OpenTelemetry tracing |

**Gate result: PASS — all 9 principles satisfied. Proceeding to Phase 0.**

## Project Structure

### Documentation (this feature)

```text
specs/001-config-app/
├── plan.md              # This file (/speckit.plan command output)
├── research.md          # Phase 0 output
├── data-model.md        # Phase 1 output
├── quickstart.md        # Phase 1 output
├── contracts/           # Phase 1 output (OpenAPI specs)
└── tasks.md             # Phase 2 output (/speckit.tasks command)
```

### Source Code (repository root)

```text
config-app-backend/
├── pom.xml
├── Dockerfile
├── src/
│   ├── main/
│   │   ├── java/com/inloader/config/
│   │   │   ├── ConfigApplication.java
│   │   │   ├── domain/
│   │   │   │   ├── model/          # JPA entities (Product, Parameter, Rule, Condition, Outcome, Partner, RuleVersion)
│   │   │   │   └── repository/     # Spring Data JPA repositories
│   │   │   ├── service/            # Business logic services
│   │   │   ├── api/
│   │   │   │   ├── controller/     # REST controllers
│   │   │   │   ├── dto/            # Request/Response DTOs
│   │   │   │   └── validation/     # Custom validators
│   │   │   ├── security/           # Keycloak/JWT/RBAC configuration
│   │   │   └── config/             # Spring configuration classes
│   │   └── resources/
│   │       ├── application.yml
│   │       ├── application-local.yml
│   │       ├── application-prod.yml
│   │       └── db/changelog/       # Liquibase changesets
│   └── test/
│       └── java/com/inloader/config/
│           ├── unit/               # Unit tests (JUnit 5 + Mockito)
│           ├── integration/        # Integration tests (Testcontainers)
│           └── contract/           # API contract tests (REST Assured)
└── docker-compose.yml              # Dev environment (PostgreSQL + Keycloak)

config-app-frontend/
├── package.json
├── vite.config.ts
├── Dockerfile
├── src/
│   ├── main.tsx
│   ├── App.tsx
│   ├── api/                # API client (Axios, generated from OpenAPI)
│   ├── components/         # Reusable UI components
│   │   ├── common/         # Generic (Table, Form, Modal, Pagination)
│   │   └── domain/         # Domain-specific (RuleConditionEditor, OutcomeSelector)
│   ├── pages/              # Page-level views
│   │   ├── products/       # Product CRUD
│   │   ├── parameters/     # Parameter CRUD
│   │   ├── rules/          # Rule CRUD, conditions, outcomes, version history
│   │   ├── partners/       # Partner management
│   │   └── overview/       # Rule overview with validation warnings
│   ├── hooks/              # Custom React hooks
│   ├── types/              # TypeScript type definitions
│   └── utils/              # Helpers and formatters
└── tests/
    ├── unit/               # Vitest + React Testing Library
    └── e2e/                # Playwright E2E tests

deploy/
├── kubernetes/
│   ├── backend-deployment.yaml
│   ├── frontend-deployment.yaml
│   └── ingress.yaml
└── docker-swarm/
    └── docker-stack.yml
```

**Structure Decision**: Web application structure (Option 2) selected because the
feature explicitly requires a frontend (UI) and backend (API) per the constitution's
Component Architecture principle (VII). Backend and frontend are separate build
artifacts, each with their own Dockerfile, enabling independent scaling and deployment.

## Constitution Re-Check (Post Phase 1 Design)

| # | Principle | Status | Evidence from Design Artifacts |
|---|-----------|--------|-------------------------------|
| I | API-First Design | ✅ PASS | `contracts/config-api.yaml` — OpenAPI 3.0.3 spec with 20 endpoints, full request/response schemas, pagination, error model |
| II | Test-Driven Development | ✅ PASS | `quickstart.md` documents test commands; project structure includes `unit/`, `integration/`, `contract/`, `e2e/` test directories |
| III | Performance & Horizontal Scalability | ✅ PASS | `data-model.md` defines database indexes (GiST for range overlap, composite for multi-tenancy); pagination in all list endpoints |
| IV | Containerized & Environment-Agnostic | ✅ PASS | `quickstart.md` defines Docker Compose for local dev; project structure includes K8s + Swarm manifests |
| V | Security by Design (JWT + RBAC) | ✅ PASS | `contracts/config-api.yaml` declares `bearerAuth` security scheme; API requires JWT for all endpoints |
| VI | Database Change Management (Liquibase) | ✅ PASS | `data-model.md` entities map to Liquibase-managed tables; `quickstart.md` documents `mvn liquibase:update` |
| VII | Component Architecture | ✅ PASS | Separate backend (Spring Boot) and frontend (React) modules with OpenAPI contract between them |
| VIII | Java & Build Standards | ✅ PASS | Java 21 + Maven in project structure; `research.md` confirms openapi-generator-maven-plugin |
| IX | Observability & Operational Readiness | ✅ PASS | Spring Boot Actuator health endpoint in `quickstart.md` verification step |

**Post-design gate: PASS — all 9 principles remain satisfied.**

## Complexity Tracking

> No Constitution Check violations — this section is intentionally empty.
