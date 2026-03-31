# Feature Specification: Configuration Application for Quoting System

**Feature Branch**: `001-config-app`
**Created**: 2026-03-31
**Status**: Draft
**Input**: User description: "Przygotuj aplikację konfiguracyjną dla systemu kwotującego"

## Clarifications

### Session 2026-03-31

- Q: When multiple rules match for the same product, how should their outcomes be combined? → A: Cumulative — all matching rules are applied in priority order; flat and percentage adjustments accumulate; an elimination outcome stops further rule evaluation.
- Q: Does the configuration application need versioning or audit history of rule changes? → A: Full versioning — store complete snapshots of each rule change; UI allows viewing version history and rolling back to a prior version.
- Q: What scale of configuration data should the system be designed to support? → A: Medium — up to 100 products, 200 parameters, 5,000 rules total.
- Q: Should rule configurations have an activation lifecycle (scheduling)? → A: Toggle with effective date — rules have an active/inactive status plus an optional "effective from" date; rule only applies after that date.
- Q: Should the configuration application support multi-tenancy (per-partner isolation)? → A: Multi-tenant with global fallback — each partner can have isolated product/rule configuration; if no partner-specific config exists, the shared global configuration applies.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Product & Parameter Management (Priority: P1)

As a configuration administrator, I want to define insurance product codes
and their associated parameters so that the quoting system has the foundational
data it needs to evaluate quotes.

The administrator opens the configuration application, creates a new product
by entering a unique product code and a human-readable name. Then the
administrator defines parameters — each with a unique code, a display name,
and a data type (text, numeric, or date). Finally, the administrator links
selected parameters to the product, forming a product-parameter catalogue.

**Why this priority**: Without products and parameters, no rules or outcomes
can be configured. This is the foundational data layer upon which everything
else depends.

**Independent Test**: Can be fully tested by creating a product, creating
parameters, and linking them — then verifying they appear correctly in the
product detail view. Delivers a browsable product-parameter catalogue.

**Acceptance Scenarios**:

1. **Given** no products exist, **When** the administrator creates a product
   with code "MOTOR" and name "Motor Insurance", **Then** the product appears
   in the product list with its code and name.
2. **Given** no parameters exist, **When** the administrator creates a
   parameter with code "DRIVER_AGE", display name "Driver Age", and type
   "numeric", **Then** the parameter appears in the parameter list with all
   its attributes.
3. **Given** products and parameters exist, **When** the administrator
   links parameters "DRIVER_AGE" and "VEHICLE_TYPE" to product "MOTOR",
   **Then** the product detail view shows both linked parameters.
4. **Given** a parameter is linked to a product, **When** the administrator
   removes the link, **Then** the parameter no longer appears in the
   product's parameter list.
5. **Given** a product code "MOTOR" already exists, **When** the
   administrator attempts to create another product with code "MOTOR",
   **Then** the system rejects the duplicate and displays a validation error.

---

### User Story 2 - Rule Configuration with Conditions (Priority: P2)

As a configuration administrator, I want to define rules for a product that
specify conditions on parameter values so that the quoting engine can evaluate
incoming quote requests against those conditions.

The administrator selects a product, then creates a new rule. For each rule,
the administrator adds one or more conditions. Each condition references
a parameter linked to the product and specifies a matching criterion:

- **Exact value** — a specific text, numeric, or date value
- **Range** — a closed range (from–to), open-ended lower bound (less than X),
  or open-ended upper bound (greater than X)
- **Value list** — one of a set of allowed discrete values
- **Boolean flag** — true/false for yes/no parameters

Multiple conditions within a single rule are combined with AND logic (all
must match). The administrator can also set rule priority to control
evaluation order when multiple rules match.

**Why this priority**: Rules give meaning to the product-parameter structure
from US1. Without rules, the configuration data cannot drive any quoting
logic.

**Independent Test**: Can be tested by creating a product with parameters
(US1), then adding rules with various condition types and verifying they
are correctly saved and retrievable. Delivers a fully configured rule set
visible in the UI.

**Acceptance Scenarios**:

1. **Given** product "MOTOR" has parameter "DRIVER_AGE" (numeric), **When**
   the administrator creates a rule with condition "DRIVER_AGE between 18
   and 25", **Then** the rule is saved and its condition is visible in the
   rule detail view.
2. **Given** product "MOTOR" has parameter "VEHICLE_TYPE" (text), **When**
   the administrator creates a rule with condition "VEHICLE_TYPE is one of
   [Sedan, SUV, Hatchback]", **Then** the rule shows the value list condition.
3. **Given** product "MOTOR" has parameter "POLICY_START" (date), **When**
   the administrator creates a rule with condition "POLICY_START greater
   than 2026-01-01", **Then** the rule shows the open-ended date range.
4. **Given** a rule has two conditions (DRIVER_AGE between 18–25 AND
   VEHICLE_TYPE = "SUV"), **When** viewing the rule, **Then** both
   conditions are displayed and their AND relationship is clear.
5. **Given** multiple rules exist for the same product, **When** the
   administrator sets priority 1 on Rule A and priority 2 on Rule B,
   **Then** the rule list displays them in priority order.

---

### User Story 3 - Outcome Configuration (Bonus/Malus/Elimination) (Priority: P3)

As a configuration administrator, I want to attach outcomes to rules so that
matched rules produce specific quoting adjustments or eliminate the quote
altogether.

For each rule, the administrator defines one outcome. The outcome type can be:

- **Flat bonus/malus** — a fixed monetary amount added to or subtracted from
  the base quote (positive = surcharge, negative = discount)
- **Percentage bonus/malus** — a percentage adjustment applied to the base
  quote (e.g., +15% surcharge, -10% discount)
- **Elimination** — the quote request is flagged as non-quotable; the quoting
  system should suggest no response for this product/parameter combination

**Why this priority**: Outcomes complete the rule configuration loop. Without
outcomes, rules exist but have no effect. This story turns the configuration
application into a fully functional rule management tool.

**Independent Test**: Can be tested by creating a product, parameters, and
a rule (US1 + US2), then attaching an outcome and verifying it is correctly
stored and displayed. Delivers a complete rule-with-outcome configuration.

**Acceptance Scenarios**:

1. **Given** a rule exists for product "MOTOR", **When** the administrator
   sets the outcome to "flat bonus/malus" with amount +200, **Then** the
   rule detail shows the flat surcharge of +200.
2. **Given** a rule exists for product "MOTOR", **When** the administrator
   sets the outcome to "percentage bonus/malus" with value -10%, **Then**
   the rule detail shows a 10% discount.
3. **Given** a rule exists for product "MOTOR", **When** the administrator
   sets the outcome to "elimination", **Then** the rule detail shows the
   elimination flag and a warning that matching quotes will be non-quotable.
4. **Given** a rule has an outcome configured, **When** the administrator
   changes the outcome type from "flat" to "percentage", **Then** the
   previous outcome is replaced and the new outcome is saved.
5. **Given** a rule has an elimination outcome, **When** viewing the rule
   list, **Then** the rule is visually distinguished (e.g., icon or color)
   to alert the administrator that it suppresses quotes.

---

### User Story 4 - Rule Overview & Validation (Priority: P4)

As a configuration administrator, I want to see a consolidated overview of
all rules for a product with their conditions and outcomes, and I want the
system to warn me about potential conflicts so that I can verify the
configuration is correct before it is used by the quoting engine.

The administrator opens a product and views a summary table/list showing
every rule with its priority, conditions summary, and outcome. The system
highlights potential issues such as overlapping conditions across rules
or rules without outcomes assigned.

**Why this priority**: This is a quality-of-life feature that helps prevent
configuration errors. The core CRUD functionality from US1–US3 must exist
first.

**Independent Test**: Can be tested by creating a product with multiple rules
(some overlapping, some without outcomes) and verifying the overview displays
correctly and warnings appear.

**Acceptance Scenarios**:

1. **Given** product "MOTOR" has 5 rules configured, **When** the
   administrator opens the rule overview, **Then** all 5 rules are shown
   with their priority, conditions summary, and outcome type.
2. **Given** two rules have overlapping conditions on the same parameter
   (e.g., DRIVER_AGE 18–25 and DRIVER_AGE 20–30), **When** the
   administrator views the overview, **Then** the system highlights the
   overlap as a warning.
3. **Given** a rule has no outcome assigned, **When** the administrator
   views the overview, **Then** the rule is flagged as incomplete.

---

### Edge Cases

- What happens when a parameter linked to active rules is unlinked from the
  product? The system MUST prevent unlinking and display a message listing
  the affected rules.
- What happens when a product with active rules is deleted? The system MUST
  require confirmation and warn that all associated rules and outcomes will
  be removed.
- How does the system handle a condition range where the lower bound exceeds
  the upper bound? The system MUST reject the input with a validation error.
- What happens when two rules have the same priority? The system MUST allow
  it but display a warning to the administrator.
- How does the system handle very large numbers of rules per product (e.g.,
  hundreds)? The rule list MUST support pagination or virtual scrolling.
- What happens when a parameter type is changed after it is used in rule
  conditions? The system MUST prevent the type change and display the
  dependent rules.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: System MUST allow creating, editing, and deleting insurance
  product definitions with a unique product code and a human-readable name.
- **FR-002**: System MUST allow creating, editing, and deleting parameter
  definitions with a unique parameter code, a display name, and a data type
  (text, numeric, or date).
- **FR-003**: System MUST allow linking and unlinking parameters to/from
  products. A parameter can be linked to multiple products; a product can
  have multiple parameters.
- **FR-004**: System MUST prevent unlinking a parameter from a product if
  the parameter is referenced in any active rule for that product.
- **FR-005**: System MUST allow creating, editing, and deleting rules for
  a product. Each rule belongs to exactly one product.
- **FR-005a**: Each rule MUST have an active/inactive toggle and an optional
  "effective from" date. When an effective date is set, the rule is
  considered active only on or after that date (even if the toggle is on).
  If no effective date is set, the toggle alone controls activation.
- **FR-006**: System MUST allow assigning a priority (numeric) to each rule
  to control evaluation order. When multiple rules match, all matching
  rules are applied cumulatively in priority order: flat and percentage
  bonus/malus adjustments accumulate on the base quote. If a rule with
  an elimination outcome is reached, evaluation stops and the quote is
  flagged as non-quotable.
- **FR-007**: System MUST support the following condition types on rule
  parameters:
  - Exact value match (text, numeric, or date)
  - Closed range (from–to inclusive, for numeric and date)
  - Open-ended lower bound ("less than X")
  - Open-ended upper bound ("greater than X")
  - Value list (one of a set of discrete values, for text)
  - Boolean flag (true/false)
- **FR-008**: System MUST combine multiple conditions within a single rule
  using AND logic (all conditions must match).
- **FR-009**: System MUST validate condition values against the parameter's
  data type (e.g., reject text in a numeric parameter condition).
- **FR-010**: System MUST allow attaching exactly one outcome to each rule.
  Outcome types are:
  - Flat bonus/malus (fixed monetary amount, positive or negative)
  - Percentage bonus/malus (percentage value, positive or negative)
  - Elimination (quote suppression)
- **FR-011**: System MUST display a consolidated rule overview per product
  showing priority, conditions summary, and outcome for each rule.
- **FR-012**: System MUST warn the administrator when overlapping conditions
  exist across rules for the same product and parameter.
- **FR-013**: System MUST flag rules that have no outcome assigned as
  incomplete.
- **FR-014**: System MUST support pagination or scrolling for product lists,
  parameter lists, and rule lists.
- **FR-015**: System MUST log all configuration changes (create, update,
  delete) with the identity of the user who made the change and a timestamp.
  Each change MUST store a complete snapshot of the affected rule (including
  conditions and outcome) to enable full version history.
- **FR-016**: System MUST validate all input on both the frontend and
  backend to prevent invalid data from being persisted.
- **FR-017**: System MUST prevent deletion of a product that still has
  associated rules unless the administrator explicitly confirms cascading
  deletion.
- **FR-018**: System MUST provide the configuration data via a backend API
  so that other system components (including the main quoting API, covered
  by separate requirements) can read it.
- **FR-019**: System MUST allow administrators to view the full version
  history of any rule (including conditions and outcome at each version)
  and to roll back a rule to any prior version. A rollback creates a new
  version entry (it does not erase history).
- **FR-020**: System MUST support multi-tenancy: products, parameters,
  rules, conditions, and outcomes can be scoped to a specific partner.
  A global (shared) configuration serves as the default when no
  partner-specific configuration exists for a given product.
- **FR-021**: The administrator MUST be able to manage partner definitions
  (create, edit, deactivate) and assign or override product configurations
  per partner. The UI MUST clearly indicate whether a configuration is
  global or partner-specific.

### Key Entities

- **Product**: Represents an insurance product available for quoting. Key
  attributes: unique product code, human-readable name, active/inactive
  status, creation and modification timestamps.
- **Parameter**: Represents a configurable quoting parameter. Key
  attributes: unique parameter code, display name, data type (text,
  numeric, date, boolean), creation and modification timestamps.
- **Product-Parameter Link**: A many-to-many association between products
  and parameters. A product can reference multiple parameters; a parameter
  can belong to multiple products.
- **Rule**: A named, prioritized configuration rule belonging to a single
  product. Key attributes: name/label, numeric priority, active/inactive
  status, optional "effective from" date, associated product.
- **Condition**: A matching criterion within a rule. Each condition
  references a parameter and specifies a comparison: exact value, range
  (closed, open-lower, open-upper), value list, or boolean. Multiple
  conditions per rule (AND logic).
- **Outcome**: The result of a matched rule. Each rule has exactly one
  outcome. Types: flat bonus/malus (amount), percentage bonus/malus
  (percentage), or elimination. Key attributes: outcome type, numeric
  value (for bonus/malus types), currency context (for flat amounts).
- **Partner**: An external partner/client that may have isolated product
  and rule configurations. Key attributes: unique partner code,
  human-readable name, active/inactive status. Products, rules, and
  outcomes can be scoped to a partner or left as global (shared default).

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: An administrator can create a new product with parameters
  and save a complete rule (with conditions and outcome) in under 5 minutes.
- **SC-002**: 95% of administrators successfully complete a full product
  configuration (product → parameters → rules → outcomes) on their first
  attempt without needing external help.
- **SC-003**: The rule overview for a product with 50 rules loads and
  displays within 2 seconds.
- **SC-004**: All configuration changes are persisted and survive system
  restarts without data loss.
- **SC-005**: The system correctly detects and warns about overlapping
  conditions in at least 90% of overlap scenarios tested.
- **SC-006**: Configuration data is available to other system components
  within 1 second of the administrator saving a change.
- **SC-007**: The system MUST perform correctly at medium scale: up to 100
  products, 200 parameters, and 5,000 rules total without degradation in
  response times or UI responsiveness.

## Assumptions

- The target users are internal configuration administrators with domain
  knowledge of insurance products — not end customers.
- The configuration application is an internal tool; public internet
  accessibility is not required for v1.
- The system supports multi-tenancy with global fallback: partner-specific
  configurations override global defaults. If a partner has no specific
  config for a product, the global configuration is used.
- Authentication and authorization will use the standard Keycloak / JWT /
  RBAC infrastructure defined in the InLoader constitution. The
  configuration application requires an "admin" or "configurator" role.
- The main quoting API reads configuration data but does NOT modify it.
  The communication contract between the configuration backend API and
  the main quoting API is out of scope for this feature and will be
  addressed in a separate specification.
- Currency for flat bonus/malus amounts is determined by the product
  context; the configuration application stores the numeric value only
  and does not perform currency conversion.
- The configuration database is a relational database managed via
  Liquibase migrations as defined in the constitution.
- The system is designed for medium scale: up to 100 products, 200
  parameters, and 5,000 rules total. Performance and indexing targets
  are based on this volume ceiling.
- Mobile-optimized UI is out of scope for v1; the frontend targets
  desktop browsers.
- Internationalization (i18n) of the UI is out of scope for v1; the
  interface will be in a single language.
