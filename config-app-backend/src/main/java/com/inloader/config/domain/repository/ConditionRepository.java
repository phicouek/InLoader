package com.inloader.config.domain.repository;

import com.inloader.config.domain.model.Condition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ConditionRepository extends JpaRepository<Condition, Long> {

    List<Condition> findByRuleId(Long ruleId);

    boolean existsByParameterId(Long parameterId);
}
