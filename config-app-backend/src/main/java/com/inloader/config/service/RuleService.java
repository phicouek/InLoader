package com.inloader.config.service;

import com.inloader.config.api.validation.ConditionValidator;
import com.inloader.config.domain.model.Condition;
import com.inloader.config.domain.model.Outcome;
import com.inloader.config.domain.model.Partner;
import com.inloader.config.domain.model.Product;
import com.inloader.config.domain.model.Rule;
import com.inloader.config.domain.model.RuleVersion;
import com.inloader.config.domain.repository.PartnerRepository;
import com.inloader.config.domain.repository.ProductRepository;
import com.inloader.config.domain.repository.RuleRepository;
import com.inloader.config.domain.repository.RuleVersionRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class RuleService {

    private final RuleRepository ruleRepository;
    private final RuleVersionRepository ruleVersionRepository;
    private final ProductRepository productRepository;
    private final PartnerRepository partnerRepository;
    private final ConditionValidator conditionValidator;
    private final OutcomeService outcomeService;

    public RuleService(RuleRepository ruleRepository,
                       RuleVersionRepository ruleVersionRepository,
                       ProductRepository productRepository,
                       PartnerRepository partnerRepository,
                       ConditionValidator conditionValidator,
                       OutcomeService outcomeService) {
        this.ruleRepository = ruleRepository;
        this.ruleVersionRepository = ruleVersionRepository;
        this.productRepository = productRepository;
        this.partnerRepository = partnerRepository;
        this.conditionValidator = conditionValidator;
        this.outcomeService = outcomeService;
    }

    @Transactional(readOnly = true)
    public Page<Rule> listRules(Long productId, Long partnerId, Pageable pageable) {
        if (partnerId != null) {
            return ruleRepository.findByProductIdAndPartnerId(productId, partnerId, pageable);
        }
        return ruleRepository.findByProductId(productId, pageable);
    }

    @Transactional(readOnly = true)
    public Rule getRule(Long productId, Long ruleId) {
        Rule rule = ruleRepository.findDetailedById(ruleId)
                .orElseThrow(() -> new EntityNotFoundException("Rule not found with id: " + ruleId));
        if (!rule.getProduct().getId().equals(productId)) {
            throw new EntityNotFoundException("Rule not found for product: " + productId);
        }
        return rule;
    }

    @SuppressWarnings("checkstyle:ParameterNumber")
    public Rule createRule(Long productId, String name, int priority, boolean active,
                           LocalDate effectiveFrom, Long partnerId,
                           List<ConditionRequest> conditionRequests,
                           OutcomeRequest outcomeRequest, String username) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new EntityNotFoundException("Product not found with id: " + productId));

        Rule rule = new Rule();
        rule.setProduct(product);
        rule.setName(name);
        rule.setPriority(priority);
        rule.setActive(active);
        rule.setEffectiveFrom(effectiveFrom);
        rule.setVersion(1);
        rule.setCreatedBy(username);
        rule.setUpdatedBy(username);

        if (partnerId != null) {
            Partner partner = partnerRepository.findById(partnerId)
                    .orElseThrow(() -> new EntityNotFoundException("Partner not found with id: " + partnerId));
            rule.setPartner(partner);
        }

        applyConditions(rule, conditionRequests);
        applyOutcome(rule, outcomeRequest);

        Rule saved = ruleRepository.save(rule);
        createVersionSnapshot(saved, "CREATE", username);
        return saved;
    }

    @SuppressWarnings("checkstyle:ParameterNumber")
    public Rule updateRule(Long productId, Long ruleId, String name, Integer priority,
                           Boolean active, LocalDate effectiveFrom, Long partnerId,
                           List<ConditionRequest> conditionRequests,
                           OutcomeRequest outcomeRequest, String username) {
        Rule rule = getRule(productId, ruleId);

        if (name != null) {
            rule.setName(name);
        }
        if (priority != null) {
            rule.setPriority(priority);
        }
        if (active != null) {
            rule.setActive(active);
        }
        if (effectiveFrom != null) {
            rule.setEffectiveFrom(effectiveFrom);
        }
        if (partnerId != null) {
            Partner partner = partnerRepository.findById(partnerId)
                    .orElseThrow(() -> new EntityNotFoundException("Partner not found with id: " + partnerId));
            rule.setPartner(partner);
        }

        applyConditions(rule, conditionRequests);
        applyOutcome(rule, outcomeRequest);

        rule.setVersion(rule.getVersion() + 1);
        rule.setUpdatedBy(username);

        Rule saved = ruleRepository.save(rule);
        createVersionSnapshot(saved, "UPDATE", username);
        return saved;
    }

    public void deleteRule(Long productId, Long ruleId, String username) {
        Rule rule = getRule(productId, ruleId);
        ruleVersionRepository.deleteByRuleId(ruleId);
        ruleRepository.delete(rule);
    }

    @Transactional(readOnly = true)
    public Page<RuleVersion> listVersions(Long productId, Long ruleId, Pageable pageable) {
        // Validate the rule belongs to the product
        getRule(productId, ruleId);
        return ruleVersionRepository.findByRuleIdOrderByVersionNumberDesc(ruleId, pageable);
    }

    private void applyConditions(Rule rule, List<ConditionRequest> conditionRequests) {
        if (conditionRequests == null) {
            return;
        }
        rule.getConditions().clear();
        for (ConditionRequest cr : conditionRequests) {
            conditionValidator.validate(cr.conditionType(), cr.exactValue(),
                    cr.rangeMin(), cr.rangeMax(), cr.rangeMinInclusive(), cr.rangeMaxInclusive(),
                    cr.valueList(), cr.booleanValue(), null);

            Condition condition = new Condition();
            condition.setRule(rule);
            condition.setConditionType(cr.conditionType());
            condition.setExactValue(cr.exactValue());
            condition.setRangeMin(cr.rangeMin());
            condition.setRangeMax(cr.rangeMax());
            condition.setRangeMinInclusive(cr.rangeMinInclusive());
            condition.setRangeMaxInclusive(cr.rangeMaxInclusive());
            condition.setValueList(cr.valueList());
            condition.setBooleanValue(cr.booleanValue());

            if (cr.parameterId() != null) {
                com.inloader.config.domain.model.Parameter param =
                        new com.inloader.config.domain.model.Parameter();
                param.setId(cr.parameterId());
                condition.setParameter(param);
            }

            rule.getConditions().add(condition);
        }
    }

    private void applyOutcome(Rule rule, OutcomeRequest outcomeRequest) {
        if (outcomeRequest == null) {
            return;
        }
        if (rule.getOutcome() != null) {
            outcomeService.updateOutcome(rule.getOutcome(),
                    outcomeRequest.outcomeType(), outcomeRequest.value());
        } else {
            Outcome outcome = outcomeService.createOutcome(rule,
                    outcomeRequest.outcomeType(), outcomeRequest.value());
            rule.setOutcome(outcome);
        }
    }

    private void createVersionSnapshot(Rule rule, String changeType, String username) {
        RuleVersion version = new RuleVersion();
        version.setRule(rule);
        version.setVersionNumber(rule.getVersion());
        version.setChangeType(changeType);
        version.setChangedBy(username);
        version.setChangedAt(Instant.now());

        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("name", rule.getName());
        snapshot.put("priority", rule.getPriority());
        snapshot.put("active", rule.isActive());
        snapshot.put("effectiveFrom", rule.getEffectiveFrom() != null ? rule.getEffectiveFrom().toString() : null);
        snapshot.put("version", rule.getVersion());

        List<Map<String, Object>> conditionSnapshots = new ArrayList<>();
        for (Condition c : rule.getConditions()) {
            Map<String, Object> cs = new LinkedHashMap<>();
            cs.put("conditionType", c.getConditionType());
            cs.put("exactValue", c.getExactValue());
            cs.put("rangeMin", c.getRangeMin());
            cs.put("rangeMax", c.getRangeMax());
            cs.put("rangeMinInclusive", c.getRangeMinInclusive());
            cs.put("rangeMaxInclusive", c.getRangeMaxInclusive());
            cs.put("valueList", c.getValueList());
            cs.put("booleanValue", c.getBooleanValue());
            conditionSnapshots.add(cs);
        }
        snapshot.put("conditions", conditionSnapshots);

        if (rule.getOutcome() != null) {
            Map<String, Object> outcomeSnapshot = new LinkedHashMap<>();
            outcomeSnapshot.put("outcomeType", rule.getOutcome().getOutcomeType());
            outcomeSnapshot.put("value", rule.getOutcome().getValue());
            snapshot.put("outcome", outcomeSnapshot);
        }

        version.setSnapshot(snapshot);
        ruleVersionRepository.save(version);
    }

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

    public record OutcomeRequest(String outcomeType, BigDecimal value) {}
}
