package com.inloader.config.api.controller;

import com.inloader.config.domain.model.Parameter;
import com.inloader.config.service.ProductParameterService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/products/{productId}/parameters")
public class ProductParameterController {

    private final ProductParameterService productParameterService;

    public ProductParameterController(ProductParameterService productParameterService) {
        this.productParameterService = productParameterService;
    }

    @GetMapping
    public ResponseEntity<List<ParameterResponse>> listProductParameters(
            @PathVariable Long productId) {
        List<Parameter> parameters = productParameterService.listLinkedParameters(productId);
        return ResponseEntity.ok(parameters.stream().map(this::toResponse).toList());
    }

    @PostMapping
    public ResponseEntity<Void> linkParameter(
            @PathVariable Long productId,
            @Valid @RequestBody LinkParameterRequest request) {
        productParameterService.linkParameter(productId, request.parameterId(),
                request.displayOrder() != null ? request.displayOrder() : 0);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @DeleteMapping("/{parameterId}")
    public ResponseEntity<Void> unlinkParameter(
            @PathVariable Long productId,
            @PathVariable Long parameterId) {
        productParameterService.unlinkParameter(productId, parameterId);
        return ResponseEntity.noContent().build();
    }

    private ParameterResponse toResponse(Parameter parameter) {
        return new ParameterResponse(
                parameter.getId(),
                parameter.getParameterCode(),
                parameter.getDisplayName(),
                parameter.getDataType(),
                parameter.getCreatedAt() != null ? parameter.getCreatedAt().toString() : null,
                parameter.getUpdatedAt() != null ? parameter.getUpdatedAt().toString() : null
        );
    }

    public record LinkParameterRequest(
            @NotNull Long parameterId,
            Integer displayOrder) {
    }

    public record ParameterResponse(
            Long id, String parameterCode, String displayName, String dataType,
            String createdAt, String updatedAt) {
    }
}
