package com.inloader.config.api.validation;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ConditionValidator {

    @SuppressWarnings("checkstyle:ParameterNumber")
    public void validate(String conditionType, String exactValue,
                         String rangeMin, String rangeMax,
                         Boolean rangeMinInclusive, Boolean rangeMaxInclusive,
                         List<String> valueList, Boolean booleanValue,
                         String dataType) {
        if (conditionType == null) {
            throw new IllegalArgumentException("Condition type is required");
        }

        switch (conditionType) {
            case "EXACT" -> validateExact(exactValue);
            case "RANGE" -> validateRange(rangeMin, rangeMax);
            case "VALUE_LIST" -> validateValueList(valueList);
            case "BOOLEAN" -> validateBoolean(booleanValue);
            default -> throw new IllegalArgumentException("Unknown condition type: " + conditionType);
        }
    }

    private void validateExact(String exactValue) {
        if (exactValue == null || exactValue.isBlank()) {
            throw new IllegalArgumentException("EXACT condition requires a non-empty exactValue");
        }
    }

    private void validateRange(String rangeMin, String rangeMax) {
        if ((rangeMin == null || rangeMin.isBlank()) && (rangeMax == null || rangeMax.isBlank())) {
            throw new IllegalArgumentException("RANGE condition requires at least one of rangeMin or rangeMax");
        }
    }

    private void validateValueList(List<String> valueList) {
        if (valueList == null || valueList.isEmpty()) {
            throw new IllegalArgumentException("VALUE_LIST condition requires a non-empty valueList");
        }
    }

    private void validateBoolean(Boolean booleanValue) {
        if (booleanValue == null) {
            throw new IllegalArgumentException("BOOLEAN condition requires a booleanValue");
        }
    }
}
