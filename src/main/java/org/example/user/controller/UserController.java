package org.example.user.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.example.common.constant.ApiConstants;
import org.example.common.response.ApiResponse;
import org.example.user.dto.request.ManagedUserCreateRequest;
import org.example.user.dto.request.UserCreateRequest;
import org.example.user.dto.request.UserProfileUpdateRequest;
import org.example.user.dto.request.UserUpdateRequest;
import org.example.user.dto.response.UserResponse;
import org.example.user.service.UserService;
import org.example.user.service.CurrentUserResolver;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiConstants.USERS_ENDPOINT)
@RequiredArgsConstructor
@Validated
public class UserController {

    private final UserService userService;
    private final CurrentUserResolver currentUserResolver;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserResponse>> register(@Valid @RequestBody UserCreateRequest request) {
        UserResponse response = userService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Account registered successfully", response));
    }

    @PostMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<UserResponse>> initializeProfile(@AuthenticationPrincipal Jwt jwt) {
        if (jwt == null) {
            return authenticationRequired();
        }
        var result = userService.initializeProfile(
                jwt.getSubject(),
                jwt.getClaimAsString("email"),
                jwt.getClaimAsString("given_name"),
                jwt.getClaimAsString("family_name"));
        if (result.created()) {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponse.created("Profile initialized successfully", result.profile()));
        }
        return ResponseEntity.ok(ApiResponse.ok("Profile already exists", result.profile()));
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<UserResponse>> getCurrentProfile(@AuthenticationPrincipal Jwt jwt) {
        if (jwt == null) {
            return authenticationRequired();
        }
        return ResponseEntity.ok(ApiResponse.ok(
                "Profile retrieved successfully", userService.getCurrentProfile(jwt.getSubject())));
    }

    @PatchMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<UserResponse>> updateCurrentProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UserProfileUpdateRequest request) {
        if (jwt == null) {
            return authenticationRequired();
        }
        return ResponseEntity.ok(ApiResponse.ok(
                "Profile updated successfully", userService.updateCurrentProfile(jwt.getSubject(), request)));
    }

    private ResponseEntity<ApiResponse<UserResponse>> authenticationRequired() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiResponse.<UserResponse>error(HttpStatus.UNAUTHORIZED, "Authentication is required", null));
    }

    @GetMapping("/admin") @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Page<UserResponse>>> getAll(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(ApiResponse.ok("Users retrieved",
                userService.getAll(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")))));
    }

    @GetMapping("/admin/{id}") @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> getById(@PathVariable @Positive Long id) {
        return ResponseEntity.ok(ApiResponse.ok("User retrieved", userService.getById(id)));
    }

    @PostMapping("/admin") @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> createManaged(Authentication auth,
            @Valid @RequestBody ManagedUserCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created("User created",
                userService.createManaged(currentUserResolver.resolve(auth).getEmail(), request)));
    }

    @PatchMapping("/admin/{id}") @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<UserResponse>> updateManaged(Authentication auth,
            @PathVariable @Positive Long id, @Valid @RequestBody UserUpdateRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("User updated",
                userService.updateManaged(currentUserResolver.resolve(auth).getEmail(), id, request)));
    }
}
