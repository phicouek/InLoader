// Enums
export type DataType = 'TEXT' | 'NUMERIC' | 'DATE' | 'BOOLEAN';
export type ConditionType = 'EXACT' | 'RANGE' | 'VALUE_LIST' | 'BOOLEAN';
export type OutcomeType = 'FLAT' | 'PERCENTAGE' | 'ELIMINATION';
export type ChangeType = 'CREATE' | 'UPDATE' | 'ROLLBACK' | 'DELETE';
export type WarningType = 'OVERLAP' | 'MISSING_OUTCOME' | 'DUPLICATE_PRIORITY';

// Partner
export interface PartnerRequest {
  partnerCode: string;
  name: string;
  active?: boolean;
}

export interface Partner extends PartnerRequest {
  id: number;
  createdAt: string;
  updatedAt: string;
}

// Product
export interface ProductRequest {
  productCode: string;
  name: string;
  active?: boolean;
  partnerId?: number | null;
}

export interface Product extends ProductRequest {
  id: number;
  createdAt: string;
  updatedAt: string;
}

export interface ProductDetail extends Product {
  parameters: Parameter[];
  ruleCount: number;
}

// Parameter
export interface ParameterRequest {
  parameterCode: string;
  displayName: string;
  dataType: DataType;
}

export interface Parameter extends ParameterRequest {
  id: number;
  createdAt: string;
  updatedAt: string;
}

export interface LinkParameterRequest {
  parameterId: number;
  displayOrder?: number;
}

// Rule
export interface ConditionRequest {
  parameterId: number;
  conditionType: ConditionType;
  exactValue?: string | null;
  rangeMin?: string | null;
  rangeMax?: string | null;
  rangeMinInclusive?: boolean;
  rangeMaxInclusive?: boolean;
  valueList?: string[] | null;
  booleanValue?: boolean | null;
}

export interface OutcomeRequest {
  outcomeType: OutcomeType;
  value?: number | null;
}

export interface RuleRequest {
  name: string;
  priority: number;
  active?: boolean;
  effectiveFrom?: string | null;
  partnerId?: number | null;
  conditions?: ConditionRequest[];
  outcome?: OutcomeRequest;
}

export interface Condition {
  id: number;
  parameterId: number;
  parameterCode: string;
  parameterDisplayName: string;
  conditionType: ConditionType;
  exactValue?: string | null;
  rangeMin?: string | null;
  rangeMax?: string | null;
  rangeMinInclusive?: boolean;
  rangeMaxInclusive?: boolean;
  valueList?: string[] | null;
  booleanValue?: boolean | null;
}

export interface Outcome {
  id: number;
  outcomeType: OutcomeType;
  value?: number | null;
}

export interface RuleDetail {
  id: number;
  productId: number;
  name: string;
  priority: number;
  active: boolean;
  effectiveFrom?: string | null;
  partnerId?: number | null;
  version: number;
  conditions: Condition[];
  outcome?: Outcome;
  createdAt: string;
  updatedAt: string;
}

// Rule Overview
export interface RuleOverviewItem {
  ruleId: number;
  name: string;
  priority: number;
  active: boolean;
  effectiveFrom?: string | null;
  conditionsSummary: string;
  outcomeType?: OutcomeType;
  outcomeValue?: number | null;
  hasOutcome: boolean;
  isElimination: boolean;
}

export interface RuleWarning {
  type: WarningType;
  severity: 'WARNING' | 'INFO';
  message: string;
  affectedRuleIds: number[];
}

export interface RuleOverview {
  productId: number;
  productCode: string;
  totalRules: number;
  activeRules: number;
  rules: RuleOverviewItem[];
  warnings: RuleWarning[];
}

// Rule Version
export interface RuleVersion {
  id: number;
  ruleId: number;
  versionNumber: number;
  changeType: ChangeType;
  changedBy: string;
  changedAt: string;
  snapshot: Record<string, unknown>;
}

// Pagination
export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
  first: boolean;
  last: boolean;
}

// API Error
export interface ApiError {
  status: number;
  error: string;
  message: string;
  timestamp: string;
  path: string;
  validationErrors?: { field: string; message: string }[];
}
