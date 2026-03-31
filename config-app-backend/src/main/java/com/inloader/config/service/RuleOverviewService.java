package com.inloader.config.service;

import com.inloader.config.domain.model.Rule;
import com.inloader.config.domain.repository.RuleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class RuleOverviewService {

    private final RuleRepository ruleRepository;
    private final OverlapDetectionService overlapDetectionService;

    public RuleOverviewService(RuleRepository ruleRepository,
                               OverlapDetectionService overlapDetectionService) {
        this.ruleRepository = ruleRepository;
        this.overlapDetectionService = overlapDetectionService;
    }

    public RuleOverview getOverview(Long productId) {
        List<Rule> rules = ruleRepository.findByProductIdAndActiveTrue(productId);
        List<Warning> warnings = new ArrayList<>();

        detectMissingOutcomes(rules, warnings);
        detectDuplicatePriorities(rules, warnings);
        detectOverlaps(rules, warnings);

        List<RuleSummary> summaries = rules.stream()
                .map(this::toSummary)
                .toList();

        return new RuleOverview(rules.size(), summaries, warnings);
    }

    private void detectMissingOutcomes(List<Rule> rules, List<Warning> warnings) {
        for (Rule rule : rules) {
            if (rule.getOutcome() == null) {
                warnings.add(new Warning("MISSING_OUTCOME",
                        "Rule '" + rule.getName() + "' has no outcome defined",
                        rule.getId()));
            }
        }
    }

    private void detectDuplicatePriorities(List<Rule> rules, List<Warning> warnings) {
        Map<Integer, List<Rule>> byPriority = new HashMap<>();
        for (Rule rule : rules) {
            byPriority.computeIfAbsent(rule.getPriority(), k -> new ArrayList<>()).add(rule);
        }
        for (Map.Entry<Integer, List<Rule>> entry : byPriority.entrySet()) {
            if (entry.getValue().size() > 1) {
                String names = entry.getValue().stream()
                        .map(Rule::getName)
                        .reduce((a, b) -> a + ", " + b)
                        .orElse("");
                warnings.add(new Warning("DUPLICATE_PRIORITY",
                        "Rules with duplicate priority " + entry.getKey() + ": " + names,
                        null));
            }
        }
    }

    private void detectOverlaps(List<Rule> rules, List<Warning> warnings) {
        List<OverlapDetectionService.OverlapWarning> overlaps =
                overlapDetectionService.detectOverlaps(rules);
        for (OverlapDetectionService.OverlapWarning ow : overlaps) {
            warnings.add(new Warning("OVERLAP", ow.message()
                    + " (" + ow.ruleName1() + " <-> " + ow.ruleName2() + ")",
                    ow.ruleId1()));
        }
    }

    private RuleSummary toSummary(Rule rule) {
        String outcomeType = rule.getOutcome() != null
                ? rule.getOutcome().getOutcomeType() : null;
        return new RuleSummary(
                rule.getId(), rule.getName(), rule.getPriority(),
                rule.isActive(), rule.getConditions().size(),
                outcomeType);
    }

    public record RuleOverview(
            int totalRules,
            List<RuleSummary> rules,
            List<Warning> warnings
    ) {}

    public record RuleSummary(
            Long id, String name, int priority, boolean active,
            int conditionCount, String outcomeType
    ) {}

    public record Warning(String type, String message, Long ruleId) {}
}
