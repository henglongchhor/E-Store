package org.example.user.service;

import org.example.user.dto.request.ManagedUserCreateRequest;
import org.example.user.dto.request.UserCreateRequest;
import org.example.user.dto.request.UserProfileUpdateRequest;
import org.example.user.dto.request.UserUpdateRequest;
import org.example.user.dto.response.UserResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserService {
    UserResponse register(UserCreateRequest request);
    Page<UserResponse> getAll(Pageable pageable);
    UserResponse getById(Long id);
    UserResponse createManaged(String actor, ManagedUserCreateRequest request);
    UserResponse updateManaged(String actor, Long id, UserUpdateRequest request);
    UserProfileInitialization initializeProfile(
            String keycloakId, String email, String givenName, String familyName);
    UserResponse getCurrentProfile(String keycloakId);
    UserResponse updateCurrentProfile(String keycloakId, UserProfileUpdateRequest request);
}
