# Tasks: Configuration Application for Quoting System

**Input**: Design documents from `/specs/001-config-app/`
**Prerequisites**: plan.md (required), spec.md (required for user stories), research.md, data-model.md, contracts/

**Organization**: Tasks are grouped by user story to enable independent implementation and testing of each story. Test tasks are included per Constitution Principle II (TDD — NON-NEGOTIABLE).

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (e.g., US1, US2, US3, US4)
- Include exact file paths in descriptions

## Path Conventions

- **Backend**: `config-app-backend/src/main/java/com/inloader/config/`
- **Backend tests**: `config-app-backend/src/test/java/com/inloader/config/`
- **Backend resources**: `config-app-backend/src/main/resources/`
- **Frontend**: `config-app-frontend/src/`
- **Frontend tests**: `config-app-frontend/tests/`
- **Deploy**: `deploy/`

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Project initialization, build structure, and CI/CD pipeline

- [x] T001 Create project directory structure per implementation plan (config-app-backend/, config-app-frontend/, deploy/docker/, deploy/kubernetes/, deploy/docker-swarm/)
- [x] T002 Initialize Maven backend project with all dependencies (Spring Boot 3.3, Spring Data JPA, Spring Security OAuth2, Liquibase, springdoc-openapi, openapi-generator-maven-plugin, JUnit 5, Testcontainers, REST Assured, Checkstyle, SpotBugs, OWASP Dependency-Check) in config-app-backend/pom.xml
- [x] T003 [P] Initialize React/Vite frontend project with dependencies (React 18, TypeScript 5, Vite 5, React Router, React Hook Form, Axios, Vitest, React Testing Library, Playwright) in config-app-frontend/package.json and config-app-frontend/vite.config.ts
- [x] T004 [P] Create Docker Compose for local development (PostgreSQL 16 + Keycloak 25 with realm import) in deploy/docker/docker-compose.yml
- [x] T005 [P] Create multi-stage Dockerfiles for backend and frontend in config-app-backend/Dockerfile and config-app-frontend/Dockerfile
- [x] T006 Create CI/CD pipeline configuration (.github/workflows/ci.yml) with 6 mandatory stages: (1) compilation + static analysis (Checkstyle/SpotBugs), (2) unit tests with 80% coverage gate (JaCoCo), (3) integration + E2E tests, (4) security scans (OWASP Dependency-Check + Trivy container scan), (5) Liquibase migration validation, (6) Docker image build
- [x] T007 [P] Add static analysis configuration (Checkstyle rules + SpotBugs plugin + OWASP Dependency-Check plugin) to config-app-backend/pom.xml

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Core infrastructure that MUST be complete before ANY user story can be implemented

**⚠️ CRITICAL**: No user story work can begin until this phase is complete

- [x] T008 Create Liquibase master changelog and changesets for all 8 entities (partner, product, parameter, product_parameter, rule, condition, outcome, rule_version) with indexes, constraints, and rollback definitions in config-app-backend/src/main/resources/db/changelog/
- [x] T009 [P] Configure Spring Security OAuth2 Resource Server with Keycloak JWT validation and RBAC roles (admin, configurator) in config-app-backend/src/main/java/com/inloader/config/security/SecurityConfig.java
- [x] T010 [P] Create Spring Boot application configuration profiles (application.yml, application-local.yml, application-prod.yml) in config-app-backend/src/main/resources/
- [x] T011 [P] Configure openapi-generator-maven-plugin to generate controller interfaces and DTOs from specs/001-config-app/contracts/config-api.yaml in config-app-backend/pom.xml
- [x] T012 [P] Implement global exception handler with ApiError response DTO and validation error mapping in config-app-backend/src/main/java/com/inloader/config/api/GlobalExceptionHandler.java
- [x] T013 [P] Configure observability: Spring Boot Actuator (health/readiness/liveness), Micrometer metrics, Logback JSON structured logging in config-app-backend/src/main/resources/logback-spring.xml

### Partner Backend (Foundation Entity)

- [x] T014 Create Partner JPA entity and PartnerRepository in config-app-backend/src/main/java/com/inloader/config/domain/model/Partner.java and config-app-backend/src/main/java/com/inloader/config/domain/repository/PartnerRepository.java
- [x] T015 [P] Partner integration test (Testcontainers + REST Assured): CRUD operations, unique partner_code validation, active/inactive toggle — write FIRST, must FAIL before T016 in config-app-backend/src/test/java/com/inloader/config/integration/PartnerControllerIT.java
- [x] T016 Implement PartnerService (CRUD, unique partner_code validation, active/inactive toggle) in config-app-backend/src/main/java/com/inloader/config/service/PartnerService.java
- [x] T017 Implement PartnerController REST endpoints (list, create, get, update) in config-app-backend/src/main/java/com/inloader/config/api/controller/PartnerController.java

### Frontend Foundation

- [x] T018 [P] Setup frontend app shell: React Router routes, Keycloak auth context provider, Axios API client with JWT interceptor, main layout with navigation in config-app-frontend/src/App.tsx and config-app-frontend/src/api/client.ts
- [x] T019 [P] Create reusable UI components (DataTable, FormModal, Pagination, ConfirmDialog, StatusBadge) in config-app-frontend/src/components/common/
- [x] T020 [P] Create base TypeScript type definitions matching OpenAPI schemas in config-app-frontend/src/types/api.ts
- [x] T021 [P] Create Partner management pages (list with active filter, create/edit form) in config-app-frontend/src/pages/partners/PartnerListPage.tsx

**Checkpoint**: Foundation ready — user story implementation can now begin in parallel

---

## Phase 3: User Story 1 — Product & Parameter Management (Priority: P1) 🎯 MVP

**Goal**: Administrators can define products with unique codes, create parameters with data types, and link parameters to products — forming the foundational product-parameter catalogue.

**Independent Test**: Create a product, create parameters, link them to the product, verify they appear in the product detail view. Unlink a parameter and confirm it disappears. Attempt duplicate product code and verify rejection.

### Tests for User Story 1 (write FIRST — must FAIL before implementation)

- [x] T022 [P] [US1] Product contract test (REST Assured): list with partner filter, create, get detail with parameters, update, delete with cascade confirmation in config-app-backend/src/test/java/com/inloader/config/contract/ProductControllerContractTest.java
- [x] T023 [P] [US1] Parameter contract test (REST Assured): list with dataType filter, create, get, update, prevent data_type change when used in conditions in config-app-backend/src/test/java/com/inloader/config/contract/ParameterControllerContractTest.java
- [x] T024 [P] [US1] ProductParameter integration test (Testcontainers): link, unlink, prevent unlink when parameter is referenced by active rule (FR-004) in config-app-backend/src/test/java/com/inloader/config/integration/ProductParameterIT.java
- [x] T025 [P] [US1] Product frontend unit test (Vitest): ProductListPage renders products, partner filter works, create form validates unique code in config-app-frontend/tests/unit/ProductListPage.test.tsx

### Backend Implementation

- [x] T026 [P] [US1] Create Product JPA entity (partner-scoped unique product_code, active toggle) and ProductRepository with partner-aware queries in config-app-backend/src/main/java/com/inloader/config/domain/model/Product.java and config-app-backend/src/main/java/com/inloader/config/domain/repository/ProductRepository.java
- [x] T027 [P] [US1] Create Parameter JPA entity (unique parameter_code, data_type enum) and ParameterRepository in config-app-backend/src/main/java/com/inloader/config/domain/model/Parameter.java and config-app-backend/src/main/java/com/inloader/config/domain/repository/ParameterRepository.java
- [x] T028 [P] [US1] Create ProductParameter JPA entity (join table with display_order) and ProductParameterRepository in config-app-backend/src/main/java/com/inloader/config/domain/model/ProductParameter.java and config-app-backend/src/main/java/com/inloader/config/domain/repository/ProductParameterRepository.java
- [x] T029 [US1] Implement ProductService (CRUD with partner-scoped uniqueness, cascade delete check for active rules per FR-017) in config-app-backend/src/main/java/com/inloader/config/service/ProductService.java
- [x] T030 [US1] Implement ParameterService (CRUD, prevent data_type change when parameter is used in rule conditions per Edge Case constraint) in config-app-backend/src/main/java/com/inloader/config/service/ParameterService.java
- [x] T031 [US1] Implement ProductParameterService (link/unlink with active rule reference check preventing unlink per FR-004) in config-app-backend/src/main/java/com/inloader/config/service/ProductParameterService.java
- [x] T032 [P] [US1] Implement ProductController REST endpoints (list with partner filter, create, get detail with parameters, update, delete with cascade) and ProductParameterController (GET /products/{productId}/parameters, POST link, DELETE unlink) in config-app-backend/src/main/java/com/inloader/config/api/controller/ProductController.java and config-app-backend/src/main/java/com/inloader/config/api/controller/ProductParameterController.java
- [x] T033 [P] [US1] Implement ParameterController REST endpoints (list with dataType filter, create, get, update) in config-app-backend/src/main/java/com/inloader/config/api/controller/ParameterController.java

### Frontend Implementation

- [x] T034 [P] [US1] Create Product list page with partner filter and active/inactive toggle in config-app-frontend/src/pages/products/ProductListPage.tsx
- [x] T035 [US1] Create Product detail page with parameter linking/unlinking and product edit form in config-app-frontend/src/pages/products/ProductDetailPage.tsx
- [x] T036 [P] [US1] Create Parameter list page and Parameter create/edit form dialog in config-app-frontend/src/pages/parameters/ParameterListPage.tsx

**Checkpoint**: User Story 1 fully functional — product-parameter catalogue browsable and manageable

---

## Phase 4: User Story 2 — Rule Configuration with Conditions (Priority: P2)

**Goal**: Administrators can define rules for a product with one or more conditions (exact, range, value-list, boolean), set priority and effective date, and manage rules within the multi-tenant context.

**Independent Test**: Select a product from US1, create a rule with multiple condition types, verify conditions display correctly. Set priorities on multiple rules and verify ordering. Toggle active/inactive and set effective date.

### Tests for User Story 2 (write FIRST — must FAIL before implementation)

- [x] T03- [ ] T037 [P] [US2] Rule contract test (REST Assured): CRUD, priority ordering, effective date filter, partner-scoped listing in config-app-backend/src/test/java/com/inloader/config/contract/RuleControllerContractTest.java
- [x] T03- [ ] T038 [P] [US2] Condition validation unit test (JUnit 5): type-specific field requirements (EXACT needs exactValue, RANGE needs at least one bound, VALUE_LIST needs non-empty array, BOOLEAN needs booleanValue), range lower>upper rejection, data type mismatch rejection per FR-009 in config-app-backend/src/test/java/com/inloader/config/unit/ConditionValidatorTest.java
- [x] T03- [ ] T039 [P] [US2] Rule integration test (Testcontainers): create rule with conditions, verify RuleVersion snapshot created on update, verify version counter increment in config-app-backend/src/test/java/com/inloader/config/integration/RuleControllerIT.java
- [x] T040 [P] [US2] RuleConditionEditor frontend unit test (Vitest): renders all 4 condition type forms, validates required fields, switches types correctly in config-app-frontend/tests/unit/RuleConditionEditor.test.tsx

### Backend Implementation

- [x] T041 [P] [US2] Create Rule JPA entity (priority, active, effective_from, version counter, partner-scoped) and RuleRepository in config-app-backend/src/main/java/com/inloader/config/domain/model/Rule.java and config-app-backend/src/main/java/com/inloader/config/domain/repository/RuleRepository.java
- [x] T042 [P] [US2] Create Condition JPA entity with single-table inheritance discriminator (EXACT, RANGE, VALUE_LIST, BOOLEAN) and ConditionRepository in config-app-backend/src/main/java/com/inloader/config/domain/model/Condition.java and config-app-backend/src/main/java/com/inloader/config/domain/repository/ConditionRepository.java
- [x] T043 [P] [US2] Create RuleVersion JPA entity (JSONB snapshot, change_type, changed_by) and RuleVersionRepository in config-app-backend/src/main/java/com/inloader/config/domain/model/RuleVersion.java and config-app-backend/src/main/java/com/inloader/config/domain/repository/RuleVersionRepository.java
- [x] T044 [US2] Implement ConditionValidator (condition_type field requirements, range bound validation, parameter data_type match per FR-009) in config-app-backend/src/main/java/com/inloader/config/api/validation/ConditionValidator.java
- [x] T045 [US2] Implement RuleService (CRUD, priority management, effective date filtering, create RuleVersion snapshot on every create/update/delete per FR-015) in config-app-backend/src/main/java/com/inloader/config/service/RuleService.java
- [x] T046 [US2] Implement RuleController REST endpoints (list rules per product with partner filter, create, get detail, update, delete) in config-app-backend/src/main/java/com/inloader/config/api/controller/RuleController.java

### Frontend Implementation

- [x] T047 [P] [US2] Create RuleConditionEditor component with dynamic form fields per condition type (exact value input, range from/to, value-list chips, boolean toggle) in config-app-frontend/src/components/domain/RuleConditionEditor.tsx
- [x] T048 [P] [US2] Create Rule list page per product with priority ordering, active/inactive badges, effective date display in config-app-frontend/src/pages/rules/RuleListPage.tsx
- [x] T049 [US2] Create Rule create/edit page with dynamic condition forms, priority input, effective date picker in config-app-frontend/src/pages/rules/RuleFormPage.tsx
- [x] T050 [US2] Create TenantSelector component for partner/global context switching across rule management views in config-app-frontend/src/components/domain/TenantSelector.tsx

**Checkpoint**: User Story 2 fully functional — rules with conditions configurable per product and tenant

---

## Phase 5: User Story 3 — Outcome Configuration (Priority: P3)

**Goal**: Administrators can attach an outcome (flat bonus/malus, percentage bonus/malus, or elimination) to each rule, completing the rule configuration loop.

**Independent Test**: Select a rule from US2, attach a flat outcome with positive value, verify surcharge display. Change to percentage, verify. Set elimination and verify warning indicator. Check rule list shows elimination rules distinctly.

### Tests for User Story 3 (write FIRST — must FAIL before implementation)

- [x] T051 [P] [US3] Outcome contract test (REST Assured): FLAT requires value, PERCENTAGE requires value, ELIMINATION value must be null, outcome included in rule detail response in config-app-backend/src/test/java/com/inloader/config/contract/OutcomeContractTest.java
- [x] T052 [P] [US3] OutcomeSelector frontend unit test (Vitest): type switch shows/hides value input, elimination warning displayed, validation enforced in config-app-frontend/tests/unit/OutcomeSelector.test.tsx

### Backend Implementation

- [x] T053 [P] [US3] Create Outcome JPA entity (outcome_type enum, nullable value, 1:1 with Rule) and OutcomeRepository in config-app-backend/src/main/java/com/inloader/config/domain/model/Outcome.java and config-app-backend/src/main/java/com/inloader/config/domain/repository/OutcomeRepository.java
- [x] T054 [US3] Implement OutcomeService (create/update with type validation: FLAT/PERCENTAGE require value, ELIMINATION requires null value) in config-app-backend/src/main/java/com/inloader/config/service/OutcomeService.java
- [x] T055 [US3] Extend RuleService and RuleController to include outcome in rule create/update requests and rule detail responses in config-app-backend/src/main/java/com/inloader/config/service/RuleService.java

### Frontend Implementation

- [x] T056 [P] [US3] Create OutcomeSelector component (type dropdown, value input for flat/percentage, elimination warning) in config-app-frontend/src/components/domain/OutcomeSelector.tsx
- [x] T057 [US3] Integrate OutcomeSelector into Rule create/edit page in config-app-frontend/src/pages/rules/RuleFormPage.tsx
- [x] T058 [US3] Add elimination visual indicator (icon/color) to rule list rows in config-app-frontend/src/pages/rules/RuleListPage.tsx

**Checkpoint**: User Story 3 fully functional — complete rule-with-outcome configuration available

---

## Phase 6: User Story 4 — Rule Overview & Validation (Priority: P4)

**Goal**: Administrators can view a consolidated overview of all rules per product with validation warnings (overlapping conditions, missing outcomes, duplicate priorities) and browse/rollback rule version history.

**Independent Test**: Create multiple rules with overlapping conditions and missing outcomes, open rule overview and verify warnings. Edit a rule, view version history, rollback to prior version and verify state restoration.

### Tests for User Story 4 (write FIRST — must FAIL before implementation)

- [x] T059 [P] [US4] OverlapDetection unit test (JUnit 5): detects numeric range overlap, date range overlap, multi-dimensional overlap (age+vehicle type), no false positives for non-overlapping ranges in config-app-backend/src/test/java/com/inloader/config/unit/OverlapDetectionServiceTest.java
- [x] T060 [P] [US4] Rule overview integration test (Testcontainers): generate warnings for OVERLAP, MISSING_OUTCOME, DUPLICATE_PRIORITY scenarios in config-app-backend/src/test/java/com/inloader/config/integration/RuleOverviewIT.java
- [x] T061 [P] [US4] Rollback integration test (Testcontainers): rollback creates new version entry, rule state matches target snapshot, version counter increments in config-app-backend/src/test/java/com/inloader/config/integration/RuleVersionIT.java

### Backend Implementation

- [x] T062 [US4] Implement OverlapDetectionService (PostgreSQL range query filtering + Java stream post-processing for multi-dimensional overlap) in config-app-backend/src/main/java/com/inloader/config/service/OverlapDetectionService.java
- [x] T063 [US4] Implement RuleOverviewService (consolidated view builder, warning generation for OVERLAP, MISSING_OUTCOME, DUPLICATE_PRIORITY) in config-app-backend/src/main/java/com/inloader/config/service/RuleOverviewService.java
- [x] T064 [US4] Add rule overview endpoint (GET /products/{productId}/rules/overview) to RuleController in config-app-backend/src/main/java/com/inloader/config/api/controller/RuleController.java
- [x] T065 [US4] Implement RuleVersionService (paginated version listing, rollback creating new version snapshot) in config-app-backend/src/main/java/com/inloader/config/service/RuleVersionService.java
- [x] T066 [US4] Add rule version endpoints (GET versions list, POST rollback) to RuleController in config-app-backend/src/main/java/com/inloader/config/api/controller/RuleController.java

### Frontend Implementation

- [x] T067 [US4] Create Rule overview page with summary table (priority, conditions summary, outcome) and validation warning panel in config-app-frontend/src/pages/overview/RuleOverviewPage.tsx
- [x] T068 [US4] Create Rule version history panel with version list, snapshot diff view, and rollback button in config-app-frontend/src/pages/rules/RuleVersionHistory.tsx

**Checkpoint**: User Story 4 fully functional — rule overview with warnings and version history with rollback available

---

## Phase 7: Polish, E2E & Performance Verification

**Purpose**: End-to-end testing, performance verification, and deployment readiness

- [x] T069 [P] Create deployment manifests: Kubernetes (backend-deployment.yaml, frontend-deployment.yaml, ingress.yaml) in deploy/kubernetes/ and Docker Swarm stack in deploy/docker-swarm/docker-stack.yml
- [x] T070 Implement frontend form validation mirroring backend constraints (required fields, code uniqueness feedback, range bound checks) across all form pages in config-app-frontend/src/
- [x] T071 Playwright E2E test: full flow — create partner → create product → add parameters → link to product → create rule with conditions → attach outcome → view overview with warnings → view version history in config-app-frontend/tests/e2e/full-config-flow.spec.ts
- [x] T072 Performance verification: seed 100 products, 200 parameters, 5,000 rules; verify rule overview p95 < 2s and CRUD p95 < 500ms (per SC-003, SC-007) in config-app-backend/src/test/java/com/inloader/config/performance/ScaleVerificationTest.java
- [x] T073 Run quickstart.md validation end-to-end: verify Docker Compose up, Liquibase migration, backend start, frontend start, health check, token acquisition, API call

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies — can start immediately
- **Foundational (Phase 2)**: Depends on Setup completion — BLOCKS all user stories
- **User Stories (Phases 3–6)**: All depend on Foundational phase completion
  - US1 (P1): Can start after Phase 2
  - US2 (P2): Depends on US1 (needs Product + Parameter entities)
  - US3 (P3): Depends on US2 (needs Rule entity)
  - US4 (P4): Depends on US2 + US3 (needs Rule + Outcome for overview/versioning)
- **Polish (Phase 7)**: Can start after Phase 2 for deployment manifests; after Phase 6 for E2E and performance

### User Story Dependencies

```
Phase 2 (Foundational)
    │
    ▼
Phase 3 (US1: Products & Parameters)
    │
    ▼
Phase 4 (US2: Rules & Conditions)
    │
    ├──────────────────┐
    ▼                  ▼
Phase 5 (US3:      Phase 6 (US4: Overview
 Outcomes)          & Versions) ← depends on US3 too
    │                  │
    └──────┬───────────┘
           ▼
    Phase 7 (Polish, E2E & Performance)
```

### TDD Workflow (Within Each User Story)

1. **Write tests FIRST** — test tasks MUST be completed and tests MUST FAIL
2. Models/entities before services
3. Services before controllers
4. Backend before frontend (API must exist for UI to consume)
5. **Verify tests PASS** after implementation
6. Core implementation before integration

### Parallel Opportunities

- **Phase 1**: T003, T004, T005 can run in parallel (after T001/T002); T006, T007 after T002
- **Phase 2**: T009, T010, T011, T012, T013 can all run in parallel (after T008)
- **Phase 2**: T018, T019, T020, T021 can run in parallel (frontend tasks, independent of backend)
- **Phase 3 Tests**: T022, T023, T024, T025 can all run in parallel (write tests first)
- **Phase 3**: T026, T027, T028 can run in parallel (entity creation)
- **Phase 3**: T032, T033 can run in parallel (controllers, after services)
- **Phase 3**: T034, T036 can run in parallel (independent pages)
- **Phase 4 Tests**: T037, T038, T039, T040 can all run in parallel
- **Phase 4**: T041, T042, T043 can run in parallel (entity creation)
- **Phase 4**: T047, T048 can run in parallel (independent components)
- **Phase 5 Tests**: T051, T052 can run in parallel
- **Phase 6 Tests**: T059, T060, T061 can all run in parallel
- **Phase 7**: T069 can run in parallel with other Phase 7 tasks

---

## Parallel Example: User Story 1

```bash
# Step 0 — Write all tests FIRST (must FAIL):
Task: T022 "Product contract test"
Task: T023 "Parameter contract test"
Task: T024 "ProductParameter integration test"
Task: T025 "Product frontend unit test"

# Step 1 — Launch all entity tasks together:
Task: T026 "Create Product JPA entity and ProductRepository"
Task: T027 "Create Parameter JPA entity and ParameterRepository"
Task: T028 "Create ProductParameter JPA entity and ProductParameterRepository"

# Step 2 — Launch services (after entities complete):
Task: T029 "Implement ProductService"
Task: T030 "Implement ParameterService"
Task: T031 "Implement ProductParameterService"

# Step 3 — Launch controllers together:
Task: T032 "Implement ProductController + ProductParameterController"
Task: T033 "Implement ParameterController"

# Step 4 — Verify backend tests PASS

# Step 5 — Launch frontend pages together:
Task: T034 "Create Product list page"
Task: T036 "Create Parameter list and create/edit pages"

# Step 6 — Product detail (depends on link/unlink API from controllers):
Task: T035 "Create Product detail page with parameter linking"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1: Setup
2. Complete Phase 2: Foundational (CRITICAL — blocks all stories)
3. Complete Phase 3: User Story 1 (tests first, then implementation)
4. **STOP and VALIDATE**: Test product-parameter catalogue independently
5. Deploy/demo if ready — delivers browsable product-parameter management

### Incremental Delivery

1. Complete Setup + Foundational → Foundation ready
2. Add User Story 1 → Test independently → **Deploy/Demo (MVP!)**
3. Add User Story 2 → Test independently → Deploy/Demo (rules with conditions)
4. Add User Story 3 → Test independently → Deploy/Demo (complete rule config)
5. Add User Story 4 → Test independently → Deploy/Demo (overview + versioning)
6. Polish + E2E + Performance → Final deployment

### Sequential Execution (Single Developer)

With one developer, follow the phases in order:
1. Setup → Foundational → US1 → US2 → US3 → US4 → Polish
2. Each phase: write tests → verify FAIL → implement → verify PASS → checkpoint

---

## Notes

- [P] tasks = different files, no dependencies on incomplete tasks
- [Story] label maps task to specific user story for traceability
- **TDD is NON-NEGOTIABLE** (Constitution Principle II): write tests, verify failure, implement, verify pass
- Each user story should be independently completable and testable
- Commit after each task or logical group
- Stop at any checkpoint to validate story independently
- All entities follow data-model.md field specifications
- All REST endpoints follow contracts/config-api.yaml schema
- Multi-tenancy (partner_id) must be applied consistently across all entities and queries
- CI/CD pipeline MUST pass all 6 stages before any merge (Constitution Development Workflow)
