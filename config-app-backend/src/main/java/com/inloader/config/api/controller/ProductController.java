package com.inloader.config.api.controller;

import com.inloader.config.domain.model.Product;
import com.inloader.config.domain.repository.RuleRepository;
import com.inloader.config.service.ProductService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.Collections;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductService productService;
    private final RuleRepository ruleRepository;

    public ProductController(ProductService productService, RuleRepository ruleRepository) {
        this.productService = productService;
        this.ruleRepository = ruleRepository;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> listProducts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Long partnerId,
            @RequestParam(required = false) Boolean active) {
        Page<Product> result = productService.listProducts(partnerId, active, PageRequest.of(page, size));
        return ResponseEntity.ok(toPageResponse(result));
    }

    @GetMapping("/{productId}")
    public ResponseEntity<ProductDetailResponse> getProduct(@PathVariable Long productId) {
        Product product = productService.getProduct(productId);
        return ResponseEntity.ok(toDetailResponse(product));
    }

    @PostMapping
    public ResponseEntity<ProductResponse> createProduct(
            @Valid @RequestBody ProductRequest request,
            Principal principal) {
        String username = SecurityUtils.extractUsername(principal);
        Product product = productService.createProduct(
                request.productCode(), request.name(),
                request.active() != null ? request.active() : true,
                request.partnerId(), username);
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(product));
    }

    @PutMapping("/{productId}")
    public ResponseEntity<ProductResponse> updateProduct(
            @PathVariable Long productId,
            @Valid @RequestBody ProductRequest request,
            Principal principal) {
        String username = SecurityUtils.extractUsername(principal);
        Product product = productService.updateProduct(
                productId, request.productCode(), request.name(),
                request.active(), request.partnerId(), username);
        return ResponseEntity.ok(toResponse(product));
    }

    @DeleteMapping("/{productId}")
    public ResponseEntity<Void> deleteProduct(
            @PathVariable Long productId,
            @RequestParam(defaultValue = "false") boolean cascade) {
        productService.deleteProduct(productId, cascade);
        return ResponseEntity.noContent().build();
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getProductCode(),
                product.getName(),
                product.isActive(),
                product.getPartnerId(),
                product.getCreatedAt() != null ? product.getCreatedAt().toString() : null,
                product.getUpdatedAt() != null ? product.getUpdatedAt().toString() : null
        );
    }

    private ProductDetailResponse toDetailResponse(Product product) {
        return new ProductDetailResponse(
                product.getId(),
                product.getProductCode(),
                product.getName(),
                product.isActive(),
                product.getPartnerId(),
                product.getCreatedAt() != null ? product.getCreatedAt().toString() : null,
                product.getUpdatedAt() != null ? product.getUpdatedAt().toString() : null,
                Collections.emptyList(),
                (int) ruleRepository.countByProductId(product.getId())
        );
    }

    private Map<String, Object> toPageResponse(Page<Product> page) {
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

    public record ProductRequest(
            @NotBlank @Size(max = 50) String productCode,
            @NotBlank @Size(max = 255) String name,
            Boolean active,
            Long partnerId) {
    }

    public record ProductResponse(
            Long id, String productCode, String name, boolean active,
            Long partnerId, String createdAt, String updatedAt) {
    }

    public record ProductDetailResponse(
            Long id, String productCode, String name, boolean active,
            Long partnerId, String createdAt, String updatedAt,
            java.util.List<?> parameters, int ruleCount) {
    }
}
