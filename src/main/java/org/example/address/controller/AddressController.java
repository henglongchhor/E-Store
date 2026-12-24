package org.example.address.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.address.dto.request.AddressCreateRequest;
import org.example.address.dto.response.AddressResponse;
import org.example.address.service.AddressService;
import org.example.user.service.CurrentUserResolver;
import org.example.common.response.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/addresses")
@RequiredArgsConstructor
public class AddressController {

    private final AddressService addressService;
    private final CurrentUserResolver currentUserResolver;

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<List<AddressResponse>>> getMine(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.ok("Addresses retrieved successfully",
                addressService.getMine(currentUserResolver.resolve(authentication))));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AddressResponse>> create(
            Authentication authentication, @Valid @RequestBody AddressCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(
                "Address created successfully", addressService.create(currentUserResolver.resolve(authentication), request)));
    }
}
