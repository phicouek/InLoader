package com.inloader.config.domain.repository;

import com.inloader.config.domain.model.Partner;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PartnerRepository extends JpaRepository<Partner, Long> {

    Optional<Partner> findByPartnerCode(String partnerCode);

    boolean existsByPartnerCode(String partnerCode);

    Page<Partner> findByActive(boolean active, Pageable pageable);
}
