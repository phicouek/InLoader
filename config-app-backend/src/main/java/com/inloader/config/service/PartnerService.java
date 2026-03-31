package com.inloader.config.service;

import com.inloader.config.domain.model.Partner;
import com.inloader.config.domain.repository.PartnerRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PartnerService {

    private final PartnerRepository partnerRepository;

    public PartnerService(PartnerRepository partnerRepository) {
        this.partnerRepository = partnerRepository;
    }

    @Transactional(readOnly = true)
    public Page<Partner> listPartners(Boolean active, Pageable pageable) {
        if (active != null) {
            return partnerRepository.findByActive(active, pageable);
        }
        return partnerRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Partner getPartner(Long id) {
        return partnerRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Partner not found with id: " + id));
    }

    public Partner createPartner(String partnerCode, String name, boolean active, String username) {
        if (partnerRepository.existsByPartnerCode(partnerCode)) {
            throw new IllegalStateException("Partner code already exists: " + partnerCode);
        }
        Partner partner = new Partner();
        partner.setPartnerCode(partnerCode);
        partner.setName(name);
        partner.setActive(active);
        partner.setCreatedBy(username);
        partner.setUpdatedBy(username);
        return partnerRepository.save(partner);
    }

    public Partner updatePartner(Long id, String partnerCode, String name, Boolean active, String username) {
        Partner partner = getPartner(id);

        if (!partner.getPartnerCode().equals(partnerCode)
                && partnerRepository.existsByPartnerCode(partnerCode)) {
            throw new IllegalStateException("Partner code already exists: " + partnerCode);
        }

        partner.setPartnerCode(partnerCode);
        partner.setName(name);
        if (active != null) {
            partner.setActive(active);
        }
        partner.setUpdatedBy(username);
        return partnerRepository.save(partner);
    }
}
