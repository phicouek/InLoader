package com.inloader.config.domain.repository;

import com.inloader.config.domain.model.Outcome;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OutcomeRepository extends JpaRepository<Outcome, Long> {

    Optional<Outcome> findByRuleId(Long ruleId);

    boolean existsByRuleId(Long ruleId);
}
