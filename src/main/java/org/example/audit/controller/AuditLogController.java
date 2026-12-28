package org.example.audit.controller;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.example.audit.dto.AuditLogResponse;
import org.example.audit.service.AuditLogService;
import org.example.common.response.ApiResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/audit-logs")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Validated
public class AuditLogController {
    private final AuditLogService service;

    @GetMapping
    public ResponseEntity<ApiResponse<org.springframework.data.domain.Page<AuditLogResponse>>> getAll(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(ApiResponse.ok("Audit logs retrieved",
                service.getAll(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")))
                        .map(AuditLogResponse::from)));
    }
}
