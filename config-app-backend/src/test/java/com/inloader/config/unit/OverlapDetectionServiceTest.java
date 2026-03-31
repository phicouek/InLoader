package com.inloader.config.unit;

import com.inloader.config.domain.model.Condition;
import com.inloader.config.domain.model.Parameter;
import com.inloader.config.domain.model.Rule;
import com.inloader.config.service.OverlapDetectionService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OverlapDetectionServiceTest {

    private final OverlapDetectionService service = new OverlapDetectionService();

    @Test
    void shouldDetectNumericRangeOverlap() {
        Rule rule1 = createRuleWithRange("AGE", "18", "25");
        Rule rule2 = createRuleWithRange("AGE", "20", "30");

        List<OverlapDetectionService.OverlapWarning> warnings = service.detectOverlaps(List.of(rule1, rule2));
        assertFalse(warnings.isEmpty(), "Should detect overlap between [18-25] and [20-30]");
    }

    @Test
    void shouldNotDetectOverlapForNonOverlappingRanges() {
        Rule rule1 = createRuleWithRange("AGE", "18", "25");
        Rule rule2 = createRuleWithRange("AGE", "30", "40");

        List<OverlapDetectionService.OverlapWarning> warnings = service.detectOverlaps(List.of(rule1, rule2));
        assertTrue(warnings.isEmpty(), "Should not detect overlap between [18-25] and [30-40]");
    }

    @Test
    void shouldDetectExactValueOverlap() {
        Rule rule1 = createRuleWithExact("VEHICLE_TYPE", "SUV");
        Rule rule2 = createRuleWithExact("VEHICLE_TYPE", "SUV");

        List<OverlapDetectionService.OverlapWarning> warnings = service.detectOverlaps(List.of(rule1, rule2));
        assertFalse(warnings.isEmpty(), "Should detect overlap for same exact values");
    }

    @Test
    void shouldNotDetectOverlapForDifferentParameters() {
        Rule rule1 = createRuleWithRange("AGE", "18", "25");
        Rule rule2 = createRuleWithRange("INCOME", "18", "25");

        List<OverlapDetectionService.OverlapWarning> warnings = service.detectOverlaps(List.of(rule1, rule2));
        assertTrue(warnings.isEmpty(), "Different parameters should not overlap");
    }

    @Test
    void shouldHandleOpenEndedRanges() {
        Rule rule1 = createRuleWithRange("AGE", "18", null);
        Rule rule2 = createRuleWithRange("AGE", null, "25");

        List<OverlapDetectionService.OverlapWarning> warnings = service.detectOverlaps(List.of(rule1, rule2));
        assertFalse(warnings.isEmpty(), "Open-ended ranges [18-inf] and [-inf-25] should overlap");
    }

    @Test
    void shouldNotDetectOverlapForAdjacentRangesWithExclusiveBoundary() {
        // [0, 18) and [18, 65] — shared boundary 18, max is exclusive in first range
        Rule rule1 = createRuleWithRangeAndInclusive("AGE", "0", "18", true, false);
        Rule rule2 = createRuleWithRangeAndInclusive("AGE", "18", "65", true, true);

        List<OverlapDetectionService.OverlapWarning> warnings = service.detectOverlaps(List.of(rule1, rule2));
        assertTrue(warnings.isEmpty(), "Adjacent ranges [0,18) and [18,65] should not overlap");
    }

    @Test
    void shouldDetectOverlapForAdjacentRangesWithBothInclusiveBoundary() {
        // [0, 18] and [18, 65] — both include 18
        Rule rule1 = createRuleWithRangeAndInclusive("AGE", "0", "18", true, true);
        Rule rule2 = createRuleWithRangeAndInclusive("AGE", "18", "65", true, true);

        List<OverlapDetectionService.OverlapWarning> warnings = service.detectOverlaps(List.of(rule1, rule2));
        assertFalse(warnings.isEmpty(), "Ranges [0,18] and [18,65] share point 18 and should overlap");
    }

    private Rule createRuleWithRange(String paramCode, String min, String max) {
        return createRuleWithRangeAndInclusive(paramCode, min, max, true, true);
    }

    private Rule createRuleWithRangeAndInclusive(String paramCode, String min, String max,
                                                  boolean minInclusive, boolean maxInclusive) {
        Rule rule = new Rule();
        rule.setId((long) (Math.random() * 10000));
        rule.setName("Rule " + paramCode + " " + min + "-" + max);

        Parameter param = new Parameter();
        param.setParameterCode(paramCode);
        param.setDataType("NUMERIC");

        Condition condition = new Condition();
        condition.setRule(rule);
        condition.setParameter(param);
        condition.setConditionType("RANGE");
        condition.setRangeMin(min);
        condition.setRangeMax(max);
        condition.setRangeMinInclusive(minInclusive);
        condition.setRangeMaxInclusive(maxInclusive);

        rule.setConditions(List.of(condition));
        return rule;
    }

    private Rule createRuleWithExact(String paramCode, String value) {
        Rule rule = new Rule();
        rule.setId((long) (Math.random() * 10000));
        rule.setName("Rule " + paramCode + " = " + value);

        Parameter param = new Parameter();
        param.setParameterCode(paramCode);
        param.setDataType("TEXT");

        Condition condition = new Condition();
        condition.setRule(rule);
        condition.setParameter(param);
        condition.setConditionType("EXACT");
        condition.setExactValue(value);

        rule.setConditions(List.of(condition));
        return rule;
    }
}
