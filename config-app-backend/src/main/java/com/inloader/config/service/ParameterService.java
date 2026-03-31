package com.inloader.config.service;

import com.inloader.config.domain.model.Parameter;
import com.inloader.config.domain.repository.ParameterRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ParameterService {

    private final ParameterRepository parameterRepository;

    public ParameterService(ParameterRepository parameterRepository) {
        this.parameterRepository = parameterRepository;
    }

    @Transactional(readOnly = true)
    public Page<Parameter> listParameters(String dataType, Pageable pageable) {
        if (dataType != null) {
            return parameterRepository.findByDataType(dataType, pageable);
        }
        return parameterRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Parameter getParameter(Long id) {
        return parameterRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Parameter not found with id: " + id));
    }

    public Parameter createParameter(String parameterCode, String displayName,
                                      String dataType, String username) {
        if (parameterRepository.existsByParameterCode(parameterCode)) {
            throw new IllegalStateException("Parameter code already exists: " + parameterCode);
        }
        Parameter parameter = new Parameter();
        parameter.setParameterCode(parameterCode);
        parameter.setDisplayName(displayName);
        parameter.setDataType(dataType);
        parameter.setCreatedBy(username);
        parameter.setUpdatedBy(username);
        return parameterRepository.save(parameter);
    }

    public Parameter updateParameter(Long id, String parameterCode, String displayName,
                                      String dataType, String username) {
        Parameter parameter = getParameter(id);

        if (!parameter.getParameterCode().equals(parameterCode)
                && parameterRepository.existsByParameterCode(parameterCode)) {
            throw new IllegalStateException("Parameter code already exists: " + parameterCode);
        }

        if (!parameter.getDataType().equals(dataType)) {
            throw new IllegalStateException("Cannot change data type of parameter that may be used in rule conditions");
        }

        parameter.setParameterCode(parameterCode);
        parameter.setDisplayName(displayName);
        parameter.setUpdatedBy(username);
        return parameterRepository.save(parameter);
    }
}
