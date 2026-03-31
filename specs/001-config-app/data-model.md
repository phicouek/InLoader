# Data Model: Configuration Application for Quoting System

**Feature**: 001-config-app | **Date**: 2026-03-31

## Entity Relationship Overview

```
Partner (optional tenant scope)
  │
  │ partner_id (nullable FK on Product, Rule)
  ▼
Product ──────< ProductParameter >────── Parameter
  │                                         │
  │ product_id                               │ parameter_id
  ▼                                         │
Rule ──────────< Condition >────────────────┘
  │
  │ rule_id
  ▼
Outcome (1:1 with Rule)
  │
  │ rule_id
  ▼
RuleVersion (audit snapshots)
```

## Entities

### Partner

Represents an external partner/client with optional isolated configuration.

| Field | Type | Constraints | Description |
|-------|------|-------------|-------------|
| id | BIGINT | PK, auto-generated | Internal surrogate key |
| partner_code | VARCHAR(50) | UNIQUE, NOT NULL | Unique partner identifier |
| name | VARCHAR(255) | NOT NULL | Human-readable partner name |
| active | BOOLEAN | NOT NULL, DEFAULT true | Active/inactive toggle |
| created_at | TIMESTAMP | NOT NULL | Creation timestamp |
| updated_at | TIMESTAMP | NOT NULL | Last modification timestamp |
| created_by | VARCHAR(255) | NOT NULL | User who created the record |
| updated_by | VARCHAR(255) | NOT NULL | User who last modified the record |

### Product

Represents an insurance product available for quoting.

| Field | Type | Constraints | Description |
|-------|------|-------------|-------------|
| id | BIGINT | PK, auto-generated | Internal surrogate key |
| product_code | VARCHAR(50) | NOT NULL | Product identifier (unique within partner scope) |
| name | VARCHAR(255) | NOT NULL | Human-readable product name |
| active | BOOLEAN | NOT NULL, DEFAULT true | Active/inactive toggle |
| partner_id | BIGINT | FK → Partner(id), NULLABLE | NULL = global, non-null = partner-specific |
| created_at | TIMESTAMP | NOT NULL | Creation timestamp |
| updated_at | TIMESTAMP | NOT NULL | Last modification timestamp |
| created_by | VARCHAR(255) | NOT NULL | User who created the record |
| updated_by | VARCHAR(255) | NOT NULL | User who last modified the record |

**Unique constraint**: `(product_code, partner_id)` — product code unique within the same tenant scope. For global products (`partner_id IS NULL`), a partial unique index on `product_code WHERE partner_id IS NULL`.

### Parameter

Represents a configurable quoting parameter.

| Field | Type | Constraints | Description |
|-------|------|-------------|-------------|
| id | BIGINT | PK, auto-generated | Internal surrogate key |
| parameter_code | VARCHAR(50) | UNIQUE, NOT NULL | Unique parameter identifier |
| display_name | VARCHAR(255) | NOT NULL | Human-readable name shown in UI |
| data_type | VARCHAR(20) | NOT NULL, CHECK IN ('TEXT','NUMERIC','DATE','BOOLEAN') | Parameter value type |
| created_at | TIMESTAMP | NOT NULL | Creation timestamp |
| updated_at | TIMESTAMP | NOT NULL | Last modification timestamp |
| created_by | VARCHAR(255) | NOT NULL | User who created the record |
| updated_by | VARCHAR(255) | NOT NULL | User who last modified the record |

**Note**: Parameters are global (not tenant-scoped). The same parameter
(e.g., DRIVER_AGE) can be used across all partners and products.

### ProductParameter (Join Table)

Many-to-many association between products and parameters.

| Field | Type | Constraints | Description |
|-------|------|-------------|-------------|
| id | BIGINT | PK, auto-generated | Internal surrogate key |
| product_id | BIGINT | FK → Product(id), NOT NULL | Associated product |
| parameter_id | BIGINT | FK → Parameter(id), NOT NULL | Associated parameter |
| display_order | INTEGER | NOT NULL, DEFAULT 0 | Ordering of parameters within product |

**Unique constraint**: `(product_id, parameter_id)`

### Rule

A named, prioritized configuration rule belonging to a single product.

| Field | Type | Constraints | Description |
|-------|------|-------------|-------------|
| id | BIGINT | PK, auto-generated | Internal surrogate key |
| product_id | BIGINT | FK → Product(id), NOT NULL | Owning product |
| name | VARCHAR(255) | NOT NULL | Human-readable rule label |
| priority | INTEGER | NOT NULL | Evaluation order (lower = higher priority) |
| active | BOOLEAN | NOT NULL, DEFAULT true | Active/inactive toggle |
| effective_from | DATE | NULLABLE | Optional effective date (rule applies on or after) |
| partner_id | BIGINT | FK → Partner(id), NULLABLE | NULL = global, non-null = partner-specific |
| version | INTEGER | NOT NULL, DEFAULT 1 | Current version counter |
| created_at | TIMESTAMP | NOT NULL | Creation timestamp |
| updated_at | TIMESTAMP | NOT NULL | Last modification timestamp |
| created_by | VARCHAR(255) | NOT NULL | User who created the record |
| updated_by | VARCHAR(255) | NOT NULL | User who last modified the record |

### Condition

A matching criterion within a rule. Uses single-table inheritance with
discriminator for different condition types.

| Field | Type | Constraints | Description |
|-------|------|-------------|-------------|
| id | BIGINT | PK, auto-generated | Internal surrogate key |
| rule_id | BIGINT | FK → Rule(id), NOT NULL | Owning rule |
| parameter_id | BIGINT | FK → Parameter(id), NOT NULL | Referenced parameter |
| condition_type | VARCHAR(20) | NOT NULL, discriminator | One of: EXACT, RANGE, VALUE_LIST, BOOLEAN |
| — *EXACT fields* | | | |
| exact_value | VARCHAR(500) | NULLABLE | Exact match value (stored as string, validated by data_type) |
| — *RANGE fields* | | | |
| range_min | VARCHAR(500) | NULLABLE | Lower bound (NULL = open-ended lower) |
| range_max | VARCHAR(500) | NULLABLE | Upper bound (NULL = open-ended upper) |
| range_min_inclusive | BOOLEAN | NULLABLE, DEFAULT true | Whether lower bound is inclusive |
| range_max_inclusive | BOOLEAN | NULLABLE, DEFAULT true | Whether upper bound is inclusive |
| — *VALUE_LIST fields* | | | |
| value_list | JSONB | NULLABLE | JSON array of allowed values, e.g., ["Sedan","SUV"] |
| — *BOOLEAN fields* | | | |
| boolean_value | BOOLEAN | NULLABLE | Expected boolean value |

**Validation rules**:
- `condition_type = 'EXACT'`: `exact_value` NOT NULL
- `condition_type = 'RANGE'`: at least one of `range_min`, `range_max` NOT NULL
- `condition_type = 'VALUE_LIST'`: `value_list` NOT NULL and non-empty array
- `condition_type = 'BOOLEAN'`: `boolean_value` NOT NULL
- `parameter_id` must reference a parameter linked to the rule's product
- Value types must match the parameter's `data_type`

### Outcome

The result of a matched rule. One-to-one with Rule.

| Field | Type | Constraints | Description |
|-------|------|-------------|-------------|
| id | BIGINT | PK, auto-generated | Internal surrogate key |
| rule_id | BIGINT | FK → Rule(id), UNIQUE, NOT NULL | Owning rule (1:1) |
| outcome_type | VARCHAR(20) | NOT NULL, CHECK IN ('FLAT','PERCENTAGE','ELIMINATION') | Type of adjustment |
| value | NUMERIC(19,4) | NULLABLE | Monetary amount (FLAT) or percentage (PERCENTAGE). NULL for ELIMINATION |

**Validation rules**:
- `outcome_type = 'FLAT'`: `value` NOT NULL (positive = surcharge, negative = discount)
- `outcome_type = 'PERCENTAGE'`: `value` NOT NULL (e.g., 15.0 = +15%, -10.0 = -10%)
- `outcome_type = 'ELIMINATION'`: `value` MUST be NULL

### RuleVersion

Immutable audit snapshot of a rule at a point in time.

| Field | Type | Constraints | Description |
|-------|------|-------------|-------------|
| id | BIGINT | PK, auto-generated | Internal surrogate key |
| rule_id | BIGINT | FK → Rule(id), NOT NULL | Referenced rule |
| version_number | INTEGER | NOT NULL | Sequential version counter |
| snapshot | JSONB | NOT NULL | Complete rule state (rule fields + conditions + outcome) |
| change_type | VARCHAR(20) | NOT NULL | CREATE, UPDATE, ROLLBACK, DELETE |
| changed_by | VARCHAR(255) | NOT NULL | User who made the change |
| changed_at | TIMESTAMP | NOT NULL | When the change occurred |

**Unique constraint**: `(rule_id, version_number)`

## State Transitions

### Rule Lifecycle

```
[DRAFT] ──(activate)──> [ACTIVE]
  │                       │   │
  │                       │   └──(deactivate)──> [INACTIVE]
  │                       │                        │
  │                       └──(edit)──> [ACTIVE] (new version)
  │                                                │
  └──(delete)──> [DELETED]  <──(delete)────────────┘
```

- Draft: rule created but not yet activated (active=false, no effective_from)
- Active: active=true AND (effective_from IS NULL OR effective_from <= today)
- Inactive: active=false
- Every edit creates a new RuleVersion snapshot before applying changes
- Delete is soft-delete: sets active=false and creates a DELETE version snapshot

### Multi-Tenancy Resolution Order

```
Request(product_code, partner_code)
  │
  ├─ Partner-specific rule exists? ──YES──> Use partner rules
  │
  └─ NO ──> Use global rules (partner_id IS NULL)
```

## Indexes

| Table | Index | Type | Purpose |
|-------|-------|------|---------|
| product | `(product_code) WHERE partner_id IS NULL` | Partial unique | Global product code uniqueness |
| product | `(product_code, partner_id)` | Unique | Partner-scoped product code uniqueness |
| product | `(partner_id)` | B-tree | Fast partner product lookup |
| rule | `(product_id, priority)` | B-tree | Rule evaluation ordering |
| rule | `(partner_id)` | B-tree | Fast partner rule lookup |
| rule | `(product_id, active, effective_from)` | B-tree | Active rule filtering |
| condition | `(rule_id)` | B-tree | Conditions per rule |
| condition | `(parameter_id)` | B-tree | Rules using a parameter |
| rule_version | `(rule_id, version_number)` | Unique, B-tree | Version history lookup |
| product_parameter | `(product_id, parameter_id)` | Unique | Prevent duplicate links |
