package com.inloader.config.api.controller;

import com.inloader.config.domain.model.Parameter;
import com.inloader.config.service.ParameterService;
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
@RequestMapping("/api/v1/parameters")
public class ParameterController {

    private final ParameterService parameterService;

    public ParameterController(ParameterService parameterService) {
        this.parameterService = parameterService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> listParameters(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String dataType) {
        Page<Parameter> result = parameterService.listParameters(dataType, PageRequest.of(page, size));
        return ResponseEntity.ok(toPageResponse(result));
    }

    @GetMapping("/{parameterId}")
    public ResponseEntity<ParameterResponse> getParameter(@PathVariable Long parameterId) {
        Parameter parameter = parameterService.getParameter(parameterId);
        return ResponseEntity.ok(toResponse(parameter));
    }

    @PostMapping
    public ResponseEntity<ParameterResponse> createParameter(
            @Valid @RequestBody ParameterRequest request,
            Principal principal) {
        String username = SecurityUtils.extractUsername(principal);
        Parameter parameter = parameterService.createParameter(
                request.parameterCode(), request.displayName(),
                request.dataType(), username);
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(parameter));
    }

    @PutMapping("/{parameterId}")
    public ResponseEntity<ParameterResponse> updateParameter(
            @PathVariable Long parameterId,
            @Valid @RequestBody ParameterRequest request,
            Principal principal) {
        String username = SecurityUtils.extractUsername(principal);
        Parameter parameter = parameterService.updateParameter(
                parameterId, request.parameterCode(), request.displayName(),
                request.dataType(), username);
        return ResponseEntity.ok(toResponse(parameter));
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

    private Map<String, Object> toPageResponse(Page<Parameter> page) {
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

    public record ParameterRequest(
            @NotBlank @Size(max = 50) String parameterCode,
            @NotBlank @Size(max = 255) String displayName,
            @NotBlank String dataType) {
    }

    public record ParameterResponse(
            Long id, String parameterCode, String displayName, String dataType,
            String createdAt, String updatedAt) {
    }
}
