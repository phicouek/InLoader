package com.inloader.config.domain.repository;

import com.inloader.config.domain.model.Parameter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ParameterRepository extends JpaRepository<Parameter, Long> {

    Optional<Parameter> findByParameterCode(String parameterCode);

    boolean existsByParameterCode(String parameterCode);

    Page<Parameter> findByDataType(String dataType, Pageable pageable);
}
