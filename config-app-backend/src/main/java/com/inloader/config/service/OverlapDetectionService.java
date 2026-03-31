package com.inloader.config.service;

import com.inloader.config.domain.model.Condition;
import com.inloader.config.domain.model.Rule;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class OverlapDetectionService {

    public List<OverlapWarning> detectOverlaps(List<Rule> rules) {
        List<OverlapWarning> warnings = new ArrayList<>();
        for (int i = 0; i < rules.size(); i++) {
            for (int j = i + 1; j < rules.size(); j++) {
                Rule r1 = rules.get(i);
                Rule r2 = rules.get(j);
                if (hasOverlappingConditions(r1, r2)) {
                    warnings.add(new OverlapWarning(
                            r1.getId(), r2.getId(),
                            r1.getName(), r2.getName(),
                            "Rules have overlapping conditions"));
                }
            }
        }
        return warnings;
    }

    private boolean hasOverlappingConditions(Rule r1, Rule r2) {
        for (Condition c1 : r1.getConditions()) {
            for (Condition c2 : r2.getConditions()) {
                if (sameParameter(c1, c2) && conditionsOverlap(c1, c2)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean sameParameter(Condition c1, Condition c2) {
        if (c1.getParameter() == null || c2.getParameter() == null) {
            return false;
        }
        String code1 = c1.getParameter().getParameterCode();
        String code2 = c2.getParameter().getParameterCode();
        if (code1 != null && code2 != null) {
            return code1.equals(code2);
        }
        if (c1.getParameter().getId() != null && c2.getParameter().getId() != null) {
            return c1.getParameter().getId().equals(c2.getParameter().getId());
        }
        return false;
    }

    private boolean conditionsOverlap(Condition c1, Condition c2) {
        String type1 = c1.getConditionType();
        String type2 = c2.getConditionType();

        if ("RANGE".equals(type1) && "RANGE".equals(type2)) {
            return rangesOverlap(c1, c2);
        }
        if ("EXACT".equals(type1) && "EXACT".equals(type2)) {
            return exactValuesOverlap(c1, c2);
        }
        return false;
    }

    private boolean rangesOverlap(Condition c1, Condition c2) {
        BigDecimal min1 = parseBigDecimal(c1.getRangeMin());
        BigDecimal max1 = parseBigDecimal(c1.getRangeMax());
        BigDecimal min2 = parseBigDecimal(c2.getRangeMin());
        BigDecimal max2 = parseBigDecimal(c2.getRangeMax());

        // Open-ended: null means unbounded
        // Overlap if: min1 <= max2 AND min2 <= max1
        // With nulls: null min = -infinity, null max = +infinity
        if (max1 != null && min2 != null) {
            int cmp = max1.compareTo(min2);
            if (cmp < 0) {
                return false;
            }
            if (cmp == 0) {
                // Shared boundary: only overlaps if BOTH sides are inclusive
                boolean max1Inc = Boolean.TRUE.equals(c1.getRangeMaxInclusive());
                boolean min2Inc = Boolean.TRUE.equals(c2.getRangeMinInclusive());
                if (!max1Inc || !min2Inc) {
                    return false;
                }
            }
        }
        if (max2 != null && min1 != null) {
            int cmp = max2.compareTo(min1);
            if (cmp < 0) {
                return false;
            }
            if (cmp == 0) {
                boolean max2Inc = Boolean.TRUE.equals(c2.getRangeMaxInclusive());
                boolean min1Inc = Boolean.TRUE.equals(c1.getRangeMinInclusive());
                if (!max2Inc || !min1Inc) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean exactValuesOverlap(Condition c1, Condition c2) {
        if (c1.getExactValue() == null || c2.getExactValue() == null) {
            return false;
        }
        return c1.getExactValue().equals(c2.getExactValue());
    }

    private BigDecimal parseBigDecimal(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return new BigDecimal(value);
    }

    public record OverlapWarning(
            Long ruleId1, Long ruleId2,
            String ruleName1, String ruleName2,
            String message
    ) {}
}
