package com.inloader.config.service;

import com.inloader.config.domain.model.Outcome;
import com.inloader.config.domain.model.Rule;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class OutcomeService {

    public Outcome createOutcome(Rule rule, String outcomeType, BigDecimal value) {
        validateOutcome(outcomeType, value);

        Outcome outcome = new Outcome();
        outcome.setRule(rule);
        outcome.setOutcomeType(outcomeType);
        outcome.setValue(value);
        return outcome;
    }

    public void updateOutcome(Outcome outcome, String outcomeType, BigDecimal value) {
        validateOutcome(outcomeType, value);
        outcome.setOutcomeType(outcomeType);
        outcome.setValue(value);
    }

    private void validateOutcome(String outcomeType, BigDecimal value) {
        switch (outcomeType) {
            case "FLAT", "PERCENTAGE" -> {
                if (value == null) {
                    throw new IllegalArgumentException(outcomeType + " outcome requires a value");
                }
            }
            case "ELIMINATION" -> {
                if (value != null) {
                    throw new IllegalArgumentException("ELIMINATION outcome must not have a value");
                }
            }
            default -> throw new IllegalArgumentException("Unknown outcome type: " + outcomeType);
        }
    }
}
