package com.inloader.config.domain.repository;

import com.inloader.config.domain.model.Rule;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RuleRepository extends JpaRepository<Rule, Long> {

    Page<Rule> findByProductId(Long productId, Pageable pageable);

    Page<Rule> findByProductIdAndPartnerId(Long productId, Long partnerId, Pageable pageable);

    Page<Rule> findByProductIdAndPartnerIsNull(Long productId, Pageable pageable);

    java.util.List<Rule> findByProductIdAndActiveTrue(Long productId);

    @EntityGraph(attributePaths = {"product", "partner", "conditions", "conditions.parameter", "outcome"})
    Optional<Rule> findDetailedById(Long id);

    long countByProductId(Long productId);
}
