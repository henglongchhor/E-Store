package org.example.payment.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.example.common.response.ApiResponse;
import org.example.payment.dto.request.PaymentCreateRequest;
import org.example.payment.dto.response.PaymentResponse;
import org.example.payment.service.PaymentService;
import org.example.user.service.CurrentUserResolver;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/payments")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Validated
public class PaymentController {

    private final PaymentService paymentService;
    private final CurrentUserResolver currentUserResolver;

    @PatchMapping("/{orderId}/confirm")
    public ResponseEntity<ApiResponse<PaymentResponse>> confirmPayment(
            Authentication authentication,
            @PathVariable @Positive Long orderId,
            @Valid @RequestBody PaymentCreateRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Payment confirmed successfully",
                paymentService.confirmPayment(orderId, request, currentUserResolver.resolve(authentication))));
    }
}
