package com.inloader.config.unit;

import com.inloader.config.api.validation.ConditionValidator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ConditionValidatorTest {

    private final ConditionValidator validator = new ConditionValidator();

    @Test
    void shouldAcceptExactConditionWithValue() {
        assertDoesNotThrow(() -> validator.validate("EXACT", "hello", null, null, null, null, null, null, "TEXT"));
    }

    @Test
    void shouldRejectExactConditionWithoutValue() {
        assertThrows(IllegalArgumentException.class,
                () -> validator.validate("EXACT", null, null, null, null, null, null, null, "TEXT"));
    }

    @Test
    void shouldAcceptRangeWithMinOnly() {
        assertDoesNotThrow(() -> validator.validate("RANGE", null, "10", null, true, true, null, null, "NUMERIC"));
    }

    @Test
    void shouldAcceptRangeWithMaxOnly() {
        assertDoesNotThrow(() -> validator.validate("RANGE", null, null, "100", true, true, null, null, "NUMERIC"));
    }

    @Test
    void shouldAcceptRangeWithBothBounds() {
        assertDoesNotThrow(() -> validator.validate("RANGE", null, "10", "100", true, true, null, null, "NUMERIC"));
    }

    @Test
    void shouldRejectRangeWithNoBounds() {
        assertThrows(IllegalArgumentException.class,
                () -> validator.validate("RANGE", null, null, null, true, true, null, null, "NUMERIC"));
    }

    @Test
    void shouldAcceptValueListWithValues() {
        assertDoesNotThrow(() -> validator.validate("VALUE_LIST", null, null, null, null, null,
                java.util.List.of("Sedan", "SUV"), null, "TEXT"));
    }

    @Test
    void shouldRejectValueListWithEmptyList() {
        assertThrows(IllegalArgumentException.class,
                () -> validator.validate("VALUE_LIST", null, null, null, null, null,
                        java.util.List.of(), null, "TEXT"));
    }

    @Test
    void shouldRejectValueListWithNullList() {
        assertThrows(IllegalArgumentException.class,
                () -> validator.validate("VALUE_LIST", null, null, null, null, null, null, null, "TEXT"));
    }

    @Test
    void shouldAcceptBooleanCondition() {
        assertDoesNotThrow(() -> validator.validate("BOOLEAN", null, null, null, null, null, null, true, "BOOLEAN"));
    }

    @Test
    void shouldRejectBooleanConditionWithoutValue() {
        assertThrows(IllegalArgumentException.class,
                () -> validator.validate("BOOLEAN", null, null, null, null, null, null, null, "BOOLEAN"));
    }

    @Test
    void shouldRejectUnknownConditionType() {
        assertThrows(IllegalArgumentException.class,
                () -> validator.validate("UNKNOWN", null, null, null, null, null, null, null, "TEXT"));
    }
}
