# Research: Configuration Application for Quoting System

**Feature**: 001-config-app | **Date**: 2026-03-31

## 1. Rule Versioning Storage Strategy

**Decision**: Dedicated `rule_version` table with JSONB snapshot column.

**Rationale**: JSON snapshots capture the entire rule state (conditions +
outcome) at a point in time as an immutable record. PostgreSQL JSONB
supports querying version history without application-side reconstruction.
Simpler to implement and query than Hibernate Envers (field-level audit)
or event sourcing (event store + projection).

**Alternatives considered**:
- Hibernate Envers: stores field-level changes — tedious to reconstruct
  complete rule state at a given version.
- Event sourcing: maximum auditability but adds operational complexity;
  overkill for configuration snapshots.

## 2. Multi-Tenancy with Global Fallback

**Decision**: Shared tables with `partner_id` column (nullable) +
application-level COALESCE pattern for fallback.

**Rationale**: A single schema reduces operational burden vs. separate
schemas per partner. `partner_id IS NULL` represents global config;
non-null values scope data to a specific partner. Spring Data JPA
Specifications handle tenant-aware queries cleanly. The COALESCE pattern
(prefer partner-specific, fall back to global) is implemented in
repository queries.

**Alternatives considered**:
- Separate schema per tenant: operationally expensive (N schemas to
  manage, backup, migrate); only justified if regulatory data isolation
  is required.
- Discriminator column (JPA inheritance): conflates tenancy with
  inheritance; adds query complexity.

## 3. Rule Condition Polymorphism

**Decision**: Single-table inheritance with discriminator column for
condition types.

**Rationale**: Condition types (exact value, range, value list, boolean)
share common fields (parameter reference, rule reference). Type-specific
fields (range bounds, value list entries) are stored in additional
columns. Single-table avoids N+1 queries from joined inheritance and
keeps the schema simple. PostgreSQL handles sparse nullable columns
efficiently.

**Alternatives considered**:
- Joined table inheritance: join overhead per query; better for deep
  hierarchies with many shared fields.
- Pure JSON column: loses JPA type safety and Hibernate validation;
  complicates condition-level queries needed for overlap detection.

## 4. Overlap Detection Algorithm

**Decision**: Two-phase approach — database-side range filtering +
Java stream post-processing.

**Rationale**: PostgreSQL range types (`int8range`, `daterange`) with
GiST indexes enable fast interval overlap queries using the `&&`
operator. This filters candidate overlapping rules in O(n log n) in the
database. Java-side post-processing handles multi-dimensional overlap
(e.g., age range AND vehicle type) and value list intersection checks.

**Alternatives considered**:
- Naive O(n²) Java comparison: acceptable at current scale (≤50
  rules/product) but degrades badly beyond 100 rules.
- Pure database window functions/CTEs: difficult to model multi-dimensional
  condition overlap in SQL alone.

## 5. Frontend Technology

**Decision**: React 18 + TypeScript 5 + Vite.

**Rationale**: React's component model handles complex nested form editing
(rule conditions, outcome selectors) well. TypeScript provides type safety
across generated API client DTOs. Vite offers fast dev builds. React
ecosystem has mature form libraries (React Hook Form) and table
components suited for admin CRUD interfaces.

**Alternatives considered**:
- Angular: heavier framework with steeper learning curve; better for
  large multi-team products, not internal admin tools.
- Vue: solid alternative but React's ecosystem (form management, data
  table libraries) is more mature for this use case.

## 6. OpenAPI Code Generation

**Decision**: `openapi-generator-maven-plugin` for controller interfaces
and DTOs + `springdoc-openapi` for runtime documentation.

**Rationale**: Contract-first approach aligns with Constitution Principle I
(API-First Design). The Maven plugin generates type-safe controller
interfaces and model classes from the OpenAPI spec, preventing drift.
`springdoc-openapi` provides Swagger UI for developer testing and keeps
documentation in sync with implementation.

**Alternatives considered**:
- springdoc-openapi alone: good for documentation but requires hand-written
  DTOs that can drift from spec.
- Hand-written controllers: more control but sacrifices contract-first
  discipline.

## 7. Key Technology Stack Summary

| Component | Technology | Version |
|-----------|-----------|---------|
| Backend framework | Spring Boot | 3.3.x |
| Java version | OpenJDK | 21 LTS |
| Database | PostgreSQL | 16 |
| ORM | Hibernate / Spring Data JPA | 6.x |
| Migrations | Liquibase | 4.x |
| Auth server | Keycloak | 25.x |
| Auth protocol | OAuth2 / JWT | — |
| API spec | OpenAPI | 3.0.3 |
| API codegen | openapi-generator-maven-plugin | 7.x |
| API docs | springdoc-openapi | 2.x |
| Build tool | Maven | 3.9.x |
| Frontend framework | React | 18.x |
| Frontend language | TypeScript | 5.x |
| Frontend bundler | Vite | 5.x |
| Frontend forms | React Hook Form | 7.x |
| Frontend HTTP | Axios (generated from OpenAPI) | 1.x |
| Unit testing (BE) | JUnit 5 + Mockito | 5.x |
| Integration testing | Testcontainers | 1.x |
| Contract testing | REST Assured | 5.x |
| Unit testing (FE) | Vitest + React Testing Library | 1.x |
| E2E testing | Playwright | 1.x |
| Static analysis | Checkstyle + SpotBugs | — |
| Container | Docker (multi-stage) | — |
| Orchestration | Kubernetes / Docker Swarm | — |
| Observability | Micrometer + OpenTelemetry + Logback (JSON) | — |
