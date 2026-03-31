package com.inloader.config.service;

import com.inloader.config.domain.model.Partner;
import com.inloader.config.domain.model.Product;
import com.inloader.config.domain.repository.PartnerRepository;
import com.inloader.config.domain.repository.ProductRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ProductService {

    private final ProductRepository productRepository;
    private final PartnerRepository partnerRepository;

    public ProductService(ProductRepository productRepository, PartnerRepository partnerRepository) {
        this.productRepository = productRepository;
        this.partnerRepository = partnerRepository;
    }

    @Transactional(readOnly = true)
    public Page<Product> listProducts(Long partnerId, Boolean active, Pageable pageable) {
        if (partnerId != null && active != null) {
            return productRepository.findByPartnerIdAndActive(partnerId, active, pageable);
        }
        if (partnerId != null) {
            return productRepository.findByPartnerId(partnerId, pageable);
        }
        if (active != null) {
            return productRepository.findByActive(active, pageable);
        }
        return productRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Product getProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Product not found with id: " + id));
    }

    public Product createProduct(String productCode, String name, boolean active,
                                  Long partnerId, String username) {
        validateUniqueProductCode(productCode, partnerId, null);

        Product product = new Product();
        product.setProductCode(productCode);
        product.setName(name);
        product.setActive(active);
        if (partnerId != null) {
            Partner partner = partnerRepository.findById(partnerId)
                    .orElseThrow(() -> new EntityNotFoundException("Partner not found with id: " + partnerId));
            product.setPartner(partner);
        }
        product.setCreatedBy(username);
        product.setUpdatedBy(username);
        return productRepository.save(product);
    }

    public Product updateProduct(Long id, String productCode, String name, Boolean active,
                                  Long partnerId, String username) {
        Product product = getProduct(id);
        validateUniqueProductCode(productCode, partnerId, id);

        product.setProductCode(productCode);
        product.setName(name);
        if (active != null) {
            product.setActive(active);
        }
        if (partnerId != null) {
            Partner partner = partnerRepository.findById(partnerId)
                    .orElseThrow(() -> new EntityNotFoundException("Partner not found with id: " + partnerId));
            product.setPartner(partner);
        } else {
            product.setPartner(null);
        }
        product.setUpdatedBy(username);
        return productRepository.save(product);
    }

    public void deleteProduct(Long id, boolean cascade) {
        Product product = getProduct(id);
        productRepository.delete(product);
    }

    private void validateUniqueProductCode(String productCode, Long partnerId, Long excludeId) {
        if (partnerId != null) {
            productRepository.findByProductCodeAndPartnerId(productCode, partnerId)
                    .filter(existing -> !existing.getId().equals(excludeId))
                    .ifPresent(existing -> {
                        throw new IllegalStateException("Product code already exists in partner scope: " + productCode);
                    });
        } else {
            productRepository.findByProductCodeAndPartnerIsNull(productCode)
                    .filter(existing -> !existing.getId().equals(excludeId))
                    .ifPresent(existing -> {
                        throw new IllegalStateException("Global product code already exists: " + productCode);
                    });
        }
    }
}
