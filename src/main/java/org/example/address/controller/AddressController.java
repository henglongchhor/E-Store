package org.example.address.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.example.address.dto.request.AddressCreateRequest;
import org.example.address.dto.request.AddressUpdateRequest;
import org.example.address.dto.response.AddressResponse;
import org.example.address.service.AddressService;
import org.example.common.response.ApiResponse;
import org.example.user.service.CurrentUserResolver;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/addresses")
@RequiredArgsConstructor
@Validated
public class AddressController {

    private final AddressService addressService;
    private final CurrentUserResolver currentUserResolver;

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<List<AddressResponse>>> getMine(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.ok("Addresses retrieved successfully",
                addressService.getMine(currentUserResolver.resolve(authentication))));
    }

    @GetMapping("/me/{id}")
    public ResponseEntity<ApiResponse<AddressResponse>> getMineById(
            Authentication authentication,
            @PathVariable @Positive Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Address retrieved successfully",
                addressService.getMineById(currentUserResolver.resolve(authentication), id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AddressResponse>> create(
            Authentication authentication, @Valid @RequestBody AddressCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(
                "Address created successfully", addressService.create(currentUserResolver.resolve(authentication), request)));
    }

    @RequestMapping(value = "/me/{id}", method = {RequestMethod.PUT, RequestMethod.PATCH})
    public ResponseEntity<ApiResponse<AddressResponse>> update(
            Authentication authentication,
            @PathVariable @Positive Long id,
            @Valid @RequestBody AddressUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Address updated successfully",
                addressService.update(currentUserResolver.resolve(authentication), id, request)));
    }

    @DeleteMapping("/me/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(
            Authentication authentication,
            @PathVariable @Positive Long id) {
        addressService.delete(currentUserResolver.resolve(authentication), id);
        return ResponseEntity.ok(ApiResponse.ok("Address deleted successfully", null));
    }
}
