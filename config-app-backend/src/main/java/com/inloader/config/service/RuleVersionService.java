package com.inloader.config.service;

import com.inloader.config.domain.model.Rule;
import com.inloader.config.domain.model.RuleVersion;
import com.inloader.config.domain.repository.RuleRepository;
import com.inloader.config.domain.repository.RuleVersionRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@Transactional
public class RuleVersionService {

    private final RuleRepository ruleRepository;
    private final RuleVersionRepository ruleVersionRepository;

    public RuleVersionService(RuleRepository ruleRepository,
                              RuleVersionRepository ruleVersionRepository) {
        this.ruleRepository = ruleRepository;
        this.ruleVersionRepository = ruleVersionRepository;
    }

    @SuppressWarnings("unchecked")
    public Rule rollback(Long productId, Long ruleId, int targetVersion,
                         String username) {
        Rule rule = ruleRepository.findById(ruleId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Rule not found with id: " + ruleId));
        if (!rule.getProduct().getId().equals(productId)) {
            throw new EntityNotFoundException(
                    "Rule not found for product: " + productId);
        }

        RuleVersion target = ruleVersionRepository
                .findByRuleIdAndVersionNumber(ruleId, targetVersion)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Version " + targetVersion + " not found for rule: " + ruleId));

        Map<String, Object> snapshot = target.getSnapshot();
        restoreFromSnapshot(rule, snapshot);

        int newVersion = rule.getVersion() + 1;
        rule.setVersion(newVersion);
        rule.setUpdatedBy(username);

        Rule saved = ruleRepository.save(rule);

        // Create rollback version entry
        RuleVersion rollbackVersion = new RuleVersion();
        rollbackVersion.setRule(saved);
        rollbackVersion.setVersionNumber(newVersion);
        rollbackVersion.setChangeType("ROLLBACK");
        rollbackVersion.setChangedBy(username);
        rollbackVersion.setChangedAt(Instant.now());

        Map<String, Object> rollbackSnapshot = new LinkedHashMap<>();
        rollbackSnapshot.put("name", saved.getName());
        rollbackSnapshot.put("priority", saved.getPriority());
        rollbackSnapshot.put("active", saved.isActive());
        rollbackSnapshot.put("version", saved.getVersion());
        rollbackSnapshot.put("rolledBackTo", targetVersion);
        rollbackVersion.setSnapshot(rollbackSnapshot);

        ruleVersionRepository.save(rollbackVersion);

        return saved;
    }

    private void restoreFromSnapshot(Rule rule, Map<String, Object> snapshot) {
        if (snapshot.containsKey("name")) {
            rule.setName((String) snapshot.get("name"));
        }
        if (snapshot.containsKey("priority")) {
            Object p = snapshot.get("priority");
            rule.setPriority(p instanceof Number ? ((Number) p).intValue() : Integer.parseInt(p.toString()));
        }
        if (snapshot.containsKey("active")) {
            Object a = snapshot.get("active");
            rule.setActive(a instanceof Boolean ? (Boolean) a : Boolean.parseBoolean(a.toString()));
        }
        if (snapshot.containsKey("effectiveFrom") && snapshot.get("effectiveFrom") != null) {
            rule.setEffectiveFrom(LocalDate.parse(snapshot.get("effectiveFrom").toString()));
        }
    }
}
