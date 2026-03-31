package com.inloader.config.api.controller;

import com.inloader.config.domain.model.Rule;
import com.inloader.config.domain.model.RuleVersion;
import com.inloader.config.service.RuleOverviewService;
import com.inloader.config.service.RuleService;
import com.inloader.config.service.RuleVersionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/products/{productId}/rules")
public class RuleController {

    private final RuleService ruleService;
    private final RuleOverviewService ruleOverviewService;
    private final RuleVersionService ruleVersionService;

    public RuleController(RuleService ruleService,
                          RuleOverviewService ruleOverviewService,
                          RuleVersionService ruleVersionService) {
        this.ruleService = ruleService;
        this.ruleOverviewService = ruleOverviewService;
        this.ruleVersionService = ruleVersionService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> listRules(
            @PathVariable Long productId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Long partnerId) {
        Page<Rule> result = ruleService.listRules(productId, partnerId, PageRequest.of(page, size));
        return ResponseEntity.ok(toPageResponse(result));
    }

    @GetMapping("/{ruleId}")
    public ResponseEntity<RuleDetailResponse> getRule(
            @PathVariable Long productId,
            @PathVariable Long ruleId) {
        Rule rule = ruleService.getRule(productId, ruleId);
        return ResponseEntity.ok(toDetailResponse(rule));
    }

    @PostMapping
    public ResponseEntity<RuleDetailResponse> createRule(
            @PathVariable Long productId,
            @Valid @RequestBody RuleRequest request,
            Principal principal) {
        String username = SecurityUtils.extractUsername(principal);
        List<RuleService.ConditionRequest> conditions = request.conditions() != null
                ? request.conditions().stream()
                    .map(c -> new RuleService.ConditionRequest(
                            c.parameterId(), c.conditionType(), c.exactValue(),
                            c.rangeMin(), c.rangeMax(), c.rangeMinInclusive(), c.rangeMaxInclusive(),
                            c.valueList(), c.booleanValue()))
                    .toList()
                : Collections.emptyList();

        RuleService.OutcomeRequest outcomeReq = request.outcome() != null
                ? new RuleService.OutcomeRequest(request.outcome().outcomeType(),
                    request.outcome().value())
                : null;

        Rule rule = ruleService.createRule(productId, request.name(), request.priority(),
                request.active() != null ? request.active() : true,
                request.effectiveFrom(), request.partnerId(), conditions, outcomeReq, username);
        return ResponseEntity.status(HttpStatus.CREATED).body(toDetailResponse(rule));
    }

    @PutMapping("/{ruleId}")
    public ResponseEntity<RuleDetailResponse> updateRule(
            @PathVariable Long productId,
            @PathVariable Long ruleId,
            @Valid @RequestBody RuleRequest request,
            Principal principal) {
        String username = SecurityUtils.extractUsername(principal);
        List<RuleService.ConditionRequest> conditions = request.conditions() != null
                ? request.conditions().stream()
                    .map(c -> new RuleService.ConditionRequest(
                            c.parameterId(), c.conditionType(), c.exactValue(),
                            c.rangeMin(), c.rangeMax(), c.rangeMinInclusive(), c.rangeMaxInclusive(),
                            c.valueList(), c.booleanValue()))
                    .toList()
                : null;

        RuleService.OutcomeRequest outcomeReq = request.outcome() != null
                ? new RuleService.OutcomeRequest(request.outcome().outcomeType(),
                    request.outcome().value())
                : null;

        Rule rule = ruleService.updateRule(productId, ruleId, request.name(), request.priority(),
                request.active(), request.effectiveFrom(), request.partnerId(), conditions,
                outcomeReq, username);
        return ResponseEntity.ok(toDetailResponse(rule));
    }

    @DeleteMapping("/{ruleId}")
    public ResponseEntity<Void> deleteRule(
            @PathVariable Long productId,
            @PathVariable Long ruleId,
            Principal principal) {
        String username = SecurityUtils.extractUsername(principal);
        ruleService.deleteRule(productId, ruleId, username);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{ruleId}/versions")
    public ResponseEntity<Map<String, Object>> listVersions(
            @PathVariable Long productId,
            @PathVariable Long ruleId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<RuleVersion> result = ruleService.listVersions(productId, ruleId, PageRequest.of(page, size));
        return ResponseEntity.ok(toVersionPageResponse(result));
    }

    @GetMapping("/overview")
    public ResponseEntity<RuleOverviewResponse> getOverview(
            @PathVariable Long productId) {
        RuleOverviewService.RuleOverview overview = ruleOverviewService.getOverview(productId);
        List<OverviewRuleSummary> rules = overview.rules().stream()
                .map(r -> new OverviewRuleSummary(r.id(), r.name(), r.priority(),
                        r.active(), r.conditionCount(), r.outcomeType()))
                .toList();
        List<OverviewWarning> warnings = overview.warnings().stream()
                .map(w -> new OverviewWarning(w.type(), w.message(), w.ruleId()))
                .toList();
        return ResponseEntity.ok(new RuleOverviewResponse(
                overview.totalRules(), rules, warnings));
    }

    @PostMapping("/{ruleId}/rollback")
    public ResponseEntity<RuleDetailResponse> rollbackRule(
            @PathVariable Long productId,
            @PathVariable Long ruleId,
            @RequestBody RollbackRequest request,
            Principal principal) {
        String username = SecurityUtils.extractUsername(principal);
        Rule rule = ruleVersionService.rollback(productId, ruleId,
                request.targetVersion(), username);
        return ResponseEntity.ok(toDetailResponse(rule));
    }

    private Map<String, Object> toPageResponse(Page<Rule> page) {
        List<RuleResponse> content = page.getContent().stream()
                .map(this::toResponse)
                .toList();
        return Map.of(
                "content", content,
                "totalElements", page.getTotalElements(),
                "totalPages", page.getTotalPages(),
                "number", page.getNumber(),
                "size", page.getSize()
        );
    }

    private Map<String, Object> toVersionPageResponse(Page<RuleVersion> page) {
        List<VersionResponse> content = page.getContent().stream()
                .map(v -> new VersionResponse(v.getId(), v.getVersionNumber(),
                        v.getChangeType(), v.getChangedBy(),
                        v.getChangedAt() != null ? v.getChangedAt().toString() : null,
                        v.getSnapshot()))
                .toList();
        return Map.of(
                "content", content,
                "totalElements", page.getTotalElements(),
                "totalPages", page.getTotalPages(),
                "number", page.getNumber(),
                "size", page.getSize()
        );
    }

    private RuleResponse toResponse(Rule rule) {
        String outcomeType = rule.getOutcome() != null ? rule.getOutcome().getOutcomeType() : null;
        return new RuleResponse(
                rule.getId(), rule.getName(), rule.getPriority(),
                rule.isActive(), rule.getEffectiveFrom(),
                rule.getPartnerId(), rule.getVersion(),
                rule.getProduct().getId(), outcomeType);
    }

    private RuleDetailResponse toDetailResponse(Rule rule) {
        List<ConditionResponse> conditions = rule.getConditions().stream()
                .map(c -> new ConditionResponse(
                        c.getId(), c.getParameter() != null ? c.getParameter().getId() : null,
                        c.getConditionType(), c.getExactValue(),
                        c.getRangeMin(), c.getRangeMax(),
                        c.getRangeMinInclusive(), c.getRangeMaxInclusive(),
                        c.getValueList(), c.getBooleanValue()))
                .toList();

        OutcomeResponse outcomeResp = null;
        if (rule.getOutcome() != null) {
            outcomeResp = new OutcomeResponse(
                    rule.getOutcome().getId(),
                    rule.getOutcome().getOutcomeType(),
                    rule.getOutcome().getValue());
        }

        return new RuleDetailResponse(
                rule.getId(), rule.getName(), rule.getPriority(),
                rule.isActive(), rule.getEffectiveFrom(),
                rule.getPartnerId(), rule.getVersion(),
                rule.getProduct().getId(),
                conditions, outcomeResp);
    }

    public record RuleRequest(
            @NotBlank String name,
            int priority,
            Boolean active,
            LocalDate effectiveFrom,
            Long partnerId,
            List<ConditionRequest> conditions,
            OutcomeRequestBody outcome
    ) {}

    public record ConditionRequest(
            Long parameterId,
            String conditionType,
            String exactValue,
            String rangeMin,
            String rangeMax,
            Boolean rangeMinInclusive,
            Boolean rangeMaxInclusive,
            List<String> valueList,
            Boolean booleanValue
    ) {}

    public record RuleResponse(
            Long id, String name, int priority, boolean active,
            LocalDate effectiveFrom, Long partnerId, int version, Long productId,
            String outcomeType
    ) {}

    public record RuleDetailResponse(
            Long id, String name, int priority, boolean active,
            LocalDate effectiveFrom, Long partnerId, int version, Long productId,
            List<ConditionResponse> conditions, OutcomeResponse outcome
    ) {}

    public record ConditionResponse(
            Long id, Long parameterId, String conditionType,
            String exactValue, String rangeMin, String rangeMax,
            Boolean rangeMinInclusive, Boolean rangeMaxInclusive,
            List<String> valueList, Boolean booleanValue
    ) {}

    public record OutcomeResponse(Long id, String outcomeType, BigDecimal value) {}

    public record OutcomeRequestBody(String outcomeType, BigDecimal value) {}

    public record VersionResponse(
            Long id, int versionNumber, String changeType,
            String changedBy, String changedAt, Map<String, Object> snapshot
    ) {}

    public record RollbackRequest(int targetVersion) {}

    public record RuleOverviewResponse(
            int totalRules, List<OverviewRuleSummary> rules,
            List<OverviewWarning> warnings
    ) {}

    public record OverviewRuleSummary(
            Long id, String name, int priority, boolean active,
            int conditionCount, String outcomeType
    ) {}

    public record OverviewWarning(String type, String message, Long ruleId) {}
}
