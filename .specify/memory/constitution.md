<!--
  Sync Impact Report
  ==================
  Version change: 1.0.0 → 1.1.0 (MINOR — concrete SLA target added to Principle III)
  Modified principles:
    - III. Performance & Horizontal Scalability:
        vague "response time targets MUST be defined" →
        explicit "MUST respond in under 300 ms (p95) under normal operating load"
  Added sections: none
  Removed sections: none
  Templates requiring updates:
    - .specify/templates/plan-template.md ✅ updated constraints example to <300ms p95
    - .specify/templates/spec-template.md ✅ no update needed (no performance references)
    - .specify/templates/tasks-template.md ✅ no update needed (generic performance task type unchanged)
  Follow-up TODOs:
    - Add load/performance test suite targeting the 300ms SLA to the quoting API CI pipeline
    - Define per-endpoint breakdown (e.g., simple quote <150ms, complex quote <300ms) in a
      follow-on amendment once the quoting API is designed
-->

# InLoader Constitution

## Core Principles

### I. API-First Design

All system interfaces MUST be defined as OpenAPI 3.x specifications
before implementation begins. Every public endpoint MUST have a
corresponding OpenAPI document committed to the repository. Contract
changes MUST be reviewed and versioned independently. Internal
service-to-service communication MUST also follow documented API
contracts.

**Rationale**: OpenAPI-first ensures consistent client integration,
enables automated SDK generation, and provides a single source of
truth for external consumers of the quoting API.

### II. Test-Driven Development (NON-NEGOTIABLE)

TDD is mandatory for all production code. The Red-Green-Refactor
cycle MUST be strictly enforced:

- Tests MUST be written before implementation code
- Tests MUST fail before the corresponding implementation is added
- Unit test coverage MUST be at minimum 80% measured per module
- E2E tests MUST cover all critical quoting paths and integration
  scenarios in line with industry practice
- Security tests MUST be integrated into the standard test suite
  and executed as part of every CI/CD pipeline run
- No code MUST be merged without passing the full test suite

**Rationale**: Insurance quoting is a regulated domain where
correctness is paramount. TDD guarantees that every behavior is
verified and regressions are caught immediately.

### III. Performance & Horizontal Scalability

The main quoting API MUST respond in under 300 ms (p95) under
normal operating load, as the primary non-functional requirement:

- The main quoting API MUST respond in under 300 ms at the 95th
  percentile under normal operating load; this target is
  NON-NEGOTIABLE and takes precedence over feature scope
- API response time MUST be measured and reported per endpoint
  and monitored continuously in all environments
- The quoting API MUST support horizontal scaling — adding
  instances MUST linearly increase throughput
- Stateless design is REQUIRED for the quoting API; session state
  MUST NOT be stored in application memory
- Caching strategies MUST be documented, justified, and evaluated
  against the 300 ms SLA budget
- Load and performance tests asserting the 300 ms p95 target MUST
  be part of the CI/CD pipeline for the quoting API module

**Rationale**: External systems depend on quoting API latency for
their own SLAs. The 300 ms p95 ceiling is the agreed upper bound
for synchronous quoting calls. Horizontal scalability ensures the
system handles traffic spikes without architectural changes.

### IV. Containerized & Environment-Agnostic Deployment

All components MUST be packaged as Docker containers and MUST NOT
depend on host-specific configurations:

- Docker images MUST be built via multi-stage builds to minimize
  image size
- Configuration MUST be injected via environment variables or
  mounted config files — never baked into images
- Deployment manifests MUST be maintained for Kubernetes and
  Docker Swarm
- The system MUST be deployable to on-premise, Google Cloud, and
  Azure environments without code changes
- Infrastructure differences MUST be abstracted through
  environment-specific configuration profiles only

**Rationale**: The quoting system serves diverse clients with
different infrastructure requirements. Environment-agnostic
containers eliminate vendor lock-in and enable flexible deployment.

### V. Security by Design (JWT + RBAC)

All API endpoints MUST be secured using JWT-based authentication
and RBAC-based authorization:

- Authentication MUST use standard identity providers (e.g.,
  Keycloak) — custom auth implementations are PROHIBITED
- Authorization MUST follow RBAC with configurable roles for
  technical accounts that access quoting endpoints
- Role-to-permission mappings MUST be configurable without code
  changes
- Security tests (OWASP Top 10 checks, dependency vulnerability
  scanning) MUST run in every CI/CD pipeline execution
- Secrets MUST NOT appear in source code, logs, or container
  images

**Rationale**: External API consumers authenticate via technical
accounts. Standards-based security (Keycloak, JWT, RBAC) provides
auditable, configurable access control required in insurance.

### VI. Database Change Management via Liquibase

All database schema changes MUST be implemented exclusively through
Liquibase changesets:

- Manual DDL/DML against any environment is PROHIBITED
- Changesets MUST be idempotent and reversible where possible
- Liquibase migrations MUST be integrated into and executed by the
  CI/CD pipeline — no out-of-band schema changes
- Each changeset MUST include a rollback definition
- Database state MUST be reproducible from scratch by running the
  full changeset history

**Rationale**: Automated, versioned schema migrations eliminate
drift between environments and ensure every deployment is
reproducible and auditable.

### VII. Component Architecture

The system MUST consist of the following discrete components, each
independently deployable:

- **Configuration Database** — stores quoting rules, product
  definitions, and system configuration
- **Configuration Application** — frontend (UI) and backend (API)
  for managing configuration data
- **Main Quoting API** — the externally-facing API called by
  third-party applications to obtain insurance quotes
- Components MUST communicate through well-defined API contracts
- Each component MUST have its own CI/CD pipeline or pipeline stage
- Shared libraries between components MUST be versioned and
  published as artifacts

**Rationale**: Clear component boundaries enable independent
scaling (especially the quoting API), independent release cycles,
and team autonomy.

### VIII. Java & Build Standards

All backend components MUST be implemented in Java:

- The project MUST use a standard build tool (Maven or Gradle)
  with reproducible builds
- Dependency versions MUST be pinned and managed centrally (BOM
  or version catalog)
- Static analysis (linting, code style) MUST be enforced in CI
- The build MUST produce Docker-ready artifacts in a single
  command

**Rationale**: Java is the mandated language. Standardizing the
build toolchain ensures consistency across all components and
simplifies CI/CD integration.

### IX. Observability & Operational Readiness

All components MUST expose health, readiness, and liveness
endpoints:

- Structured logging (JSON format) MUST be used across all
  components
- Distributed tracing MUST be supported for request flows
  spanning multiple components
- Metrics (response times, error rates, throughput) MUST be
  exported in a standard format (e.g., Prometheus)
- Alerts MUST be defined for SLA-critical thresholds on the
  quoting API

**Rationale**: Multi-environment, containerized deployment demands
consistent observability. Structured telemetry is essential for
diagnosing issues across Kubernetes, Swarm, and cloud environments.

## Architecture & Technology Stack

- **Language**: Java (LTS version)
- **Build**: Maven or Gradle with reproducible builds
- **Containers**: Docker (multi-stage builds)
- **Orchestration**: Kubernetes, Docker Swarm
- **Environments**: on-premise, Google Cloud, Azure
- **Database migrations**: Liquibase (integrated with CI/CD)
- **API specification**: OpenAPI 3.x
- **Authentication**: JWT via standard IdP (e.g., Keycloak)
- **Authorization**: RBAC with configurable technical accounts
- **Testing**: JUnit 5, integration/E2E framework (e.g.,
  Testcontainers, REST Assured), security scanners
- **Observability**: structured logging, distributed tracing,
  metrics export

## Development Workflow & Quality Gates

- Every feature MUST begin with a specification (user stories,
  acceptance criteria) before any code is written
- All code MUST be reviewed via pull request before merge
- CI/CD pipeline MUST execute on every push and MUST include:
  1. Compilation and static analysis
  2. Unit tests (minimum 80% coverage gate)
  3. Integration and E2E tests
  4. Security scans (dependency + OWASP)
  5. Liquibase migration validation
  6. Docker image build and push
- Deployment to staging MUST be automated; production deployment
  MUST require explicit approval
- Breaking API changes MUST follow a deprecation process with
  minimum one release cycle notice

## Governance

This constitution is the authoritative source of development
standards for the InLoader project. It supersedes any conflicting
practices, guidelines, or ad-hoc conventions.

- All pull requests and code reviews MUST verify compliance with
  these principles
- Deviations MUST be documented, justified, and approved before
  merge
- Amendments to this constitution require:
  1. A written proposal describing the change and its rationale
  2. Review and approval by the project lead
  3. A migration plan for any affected code or processes
  4. Version increment following semantic versioning:
     - MAJOR: principle removal or incompatible redefinition
     - MINOR: new principle or material expansion
     - PATCH: clarification, wording, or non-semantic change
- Compliance reviews MUST be conducted at least quarterly

**Version**: 1.1.0 | **Ratified**: 2026-03-31 | **Last Amended**: 2026-03-31
