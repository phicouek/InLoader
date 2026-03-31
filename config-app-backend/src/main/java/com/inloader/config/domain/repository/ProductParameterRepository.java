package com.inloader.config.domain.repository;

import com.inloader.config.domain.model.ProductParameter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductParameterRepository extends JpaRepository<ProductParameter, Long> {

    @Query("SELECT pp FROM ProductParameter pp WHERE pp.product.id = :productId ORDER BY pp.displayOrder")
    List<ProductParameter> findByProductIdOrderByDisplayOrder(@Param("productId") Long productId);

    boolean existsByProductIdAndParameterId(Long productId, Long parameterId);

    Optional<ProductParameter> findByProductIdAndParameterId(Long productId, Long parameterId);

    @Query("SELECT CASE WHEN COUNT(pp) > 0 THEN true ELSE false END FROM ProductParameter pp WHERE pp.parameter.id = :parameterId")
    boolean existsByParameterId(@Param("parameterId") Long parameterId);
}
