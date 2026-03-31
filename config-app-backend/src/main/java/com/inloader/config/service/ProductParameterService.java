package com.inloader.config.service;

import com.inloader.config.domain.model.Parameter;
import com.inloader.config.domain.model.Product;
import com.inloader.config.domain.model.ProductParameter;
import com.inloader.config.domain.repository.ParameterRepository;
import com.inloader.config.domain.repository.ProductParameterRepository;
import com.inloader.config.domain.repository.ProductRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class ProductParameterService {

    private final ProductParameterRepository productParameterRepository;
    private final ProductRepository productRepository;
    private final ParameterRepository parameterRepository;

    public ProductParameterService(ProductParameterRepository productParameterRepository,
                                    ProductRepository productRepository,
                                    ParameterRepository parameterRepository) {
        this.productParameterRepository = productParameterRepository;
        this.productRepository = productRepository;
        this.parameterRepository = parameterRepository;
    }

    @Transactional(readOnly = true)
    public List<Parameter> listLinkedParameters(Long productId) {
        productRepository.findById(productId)
                .orElseThrow(() -> new EntityNotFoundException("Product not found with id: " + productId));
        return productParameterRepository.findByProductIdOrderByDisplayOrder(productId)
                .stream()
                .map(ProductParameter::getParameter)
                .toList();
    }

    public void linkParameter(Long productId, Long parameterId, int displayOrder) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new EntityNotFoundException("Product not found with id: " + productId));
        Parameter parameter = parameterRepository.findById(parameterId)
                .orElseThrow(() -> new EntityNotFoundException("Parameter not found with id: " + parameterId));

        if (productParameterRepository.existsByProductIdAndParameterId(productId, parameterId)) {
            throw new IllegalStateException("Parameter is already linked to this product");
        }

        ProductParameter pp = new ProductParameter();
        pp.setProduct(product);
        pp.setParameter(parameter);
        pp.setDisplayOrder(displayOrder);
        productParameterRepository.save(pp);
    }

    public void unlinkParameter(Long productId, Long parameterId) {
        ProductParameter pp = productParameterRepository.findByProductIdAndParameterId(productId, parameterId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Parameter " + parameterId + " is not linked to product " + productId));
        productParameterRepository.delete(pp);
    }
}
