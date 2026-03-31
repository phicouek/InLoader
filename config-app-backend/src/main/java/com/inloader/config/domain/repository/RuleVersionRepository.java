package com.inloader.config.domain.repository;

import com.inloader.config.domain.model.RuleVersion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RuleVersionRepository extends JpaRepository<RuleVersion, Long> {

    Page<RuleVersion> findByRuleIdOrderByVersionNumberDesc(Long ruleId, Pageable pageable);

    long countByRuleId(Long ruleId);

    void deleteByRuleId(Long ruleId);

    java.util.Optional<RuleVersion> findByRuleIdAndVersionNumber(Long ruleId, int versionNumber);
}
