package com.inloader.config.api.controller;

import com.inloader.config.domain.model.Partner;
import com.inloader.config.service.PartnerService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/partners")
public class PartnerController {

    private final PartnerService partnerService;

    public PartnerController(PartnerService partnerService) {
        this.partnerService = partnerService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> listPartners(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Boolean active) {
        Page<Partner> result = partnerService.listPartners(active, PageRequest.of(page, size));
        return ResponseEntity.ok(toPageResponse(result));
    }

    @GetMapping("/{partnerId}")
    public ResponseEntity<PartnerResponse> getPartner(@PathVariable Long partnerId) {
        Partner partner = partnerService.getPartner(partnerId);
        return ResponseEntity.ok(toResponse(partner));
    }

    @PostMapping
    public ResponseEntity<PartnerResponse> createPartner(
            @Valid @RequestBody PartnerRequest request,
            Principal principal) {
        String username = SecurityUtils.extractUsername(principal);
        Partner partner = partnerService.createPartner(
                request.partnerCode(), request.name(),
                request.active() != null ? request.active() : true,
                username);
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(partner));
    }

    @PutMapping("/{partnerId}")
    public ResponseEntity<PartnerResponse> updatePartner(
            @PathVariable Long partnerId,
            @Valid @RequestBody PartnerRequest request,
            Principal principal) {
        String username = SecurityUtils.extractUsername(principal);
        Partner partner = partnerService.updatePartner(
                partnerId, request.partnerCode(), request.name(), request.active(), username);
        return ResponseEntity.ok(toResponse(partner));
    }

    private PartnerResponse toResponse(Partner partner) {
        return new PartnerResponse(
                partner.getId(),
                partner.getPartnerCode(),
                partner.getName(),
                partner.isActive(),
                partner.getCreatedAt() != null ? partner.getCreatedAt().toString() : null,
                partner.getUpdatedAt() != null ? partner.getUpdatedAt().toString() : null
        );
    }

    private Map<String, Object> toPageResponse(Page<Partner> page) {
        return Map.of(
                "content", page.getContent().stream().map(this::toResponse).toList(),
                "totalElements", page.getTotalElements(),
                "totalPages", page.getTotalPages(),
                "size", page.getSize(),
                "number", page.getNumber(),
                "first", page.isFirst(),
                "last", page.isLast()
        );
    }

    public record PartnerRequest(
            @NotBlank @Size(max = 50) String partnerCode,
            @NotBlank @Size(max = 255) String name,
            Boolean active) {
    }

    public record PartnerResponse(
            Long id, String partnerCode, String name, boolean active,
            String createdAt, String updatedAt) {
    }
}
