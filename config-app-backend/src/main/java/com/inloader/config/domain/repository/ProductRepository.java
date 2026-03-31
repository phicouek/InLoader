package com.inloader.config.domain.repository;

import com.inloader.config.domain.model.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    Page<Product> findByPartnerIdAndActive(Long partnerId, boolean active, Pageable pageable);

    Page<Product> findByPartnerId(Long partnerId, Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.partner IS NULL AND p.active = :active")
    Page<Product> findGlobalByActive(@Param("active") boolean active, Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.partner IS NULL")
    Page<Product> findGlobal(Pageable pageable);

    Page<Product> findByActive(boolean active, Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.productCode = :code AND p.partner.id = :partnerId")
    Optional<Product> findByProductCodeAndPartnerId(@Param("code") String productCode,
                                                     @Param("partnerId") Long partnerId);

    @Query("SELECT p FROM Product p WHERE p.productCode = :code AND p.partner IS NULL")
    Optional<Product> findByProductCodeAndPartnerIsNull(@Param("code") String productCode);

    @Query("SELECT CASE WHEN COUNT(p) > 0 THEN true ELSE false END FROM Product p WHERE p.productCode = :code AND p.partner.id = :partnerId")
    boolean existsByProductCodeAndPartnerId(@Param("code") String productCode, @Param("partnerId") Long partnerId);

    @Query("SELECT CASE WHEN COUNT(p) > 0 THEN true ELSE false END FROM Product p WHERE p.productCode = :code AND p.partner IS NULL")
    boolean existsByProductCodeAndPartnerIsNull(@Param("code") String productCode);
}
