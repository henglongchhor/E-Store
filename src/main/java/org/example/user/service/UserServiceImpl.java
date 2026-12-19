package org.example.user.service;

import lombok.RequiredArgsConstructor;
import org.example.audit.service.AuditLogService;
import org.example.common.exception.BadRequestException;
import org.example.common.exception.DuplicateResourceException;
import org.example.common.exception.ResourceNotFoundException;
import org.example.role.entity.Role;
import org.example.role.repository.RoleRepository;
import org.example.user.dto.request.ManagedUserCreateRequest;
import org.example.user.dto.request.UserCreateRequest;
import org.example.user.dto.request.UserUpdateRequest;
import org.example.user.dto.response.UserResponse;
import org.example.user.entity.User;
import org.example.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    @Override
    @Transactional
    public UserResponse register(UserCreateRequest request) {
        return createAccount(request, Set.of("CUSTOMER"));
    }

    @Override public Page<UserResponse> getAll(Pageable pageable) {
        return userRepository.findAll(pageable).map(UserResponse::from);
    }

    @Override public UserResponse getById(Long id) {
        return UserResponse.from(userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id)));
    }

    @Override @Transactional
    public UserResponse createManaged(String actor, ManagedUserCreateRequest request) {
        UserResponse response = createAccount(request.getUser(), request.getRoles());
        auditLogService.record(actor, "USER_CREATED", "User", response.getId(),
                "Roles: " + String.join(",", request.getRoles()));
        return response;
    }

    @Override @Transactional
    public UserResponse updateManaged(String actor, Long id, UserUpdateRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));
        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            String newEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);
            if (!newEmail.equalsIgnoreCase(user.getEmail()) && userRepository.existsByEmailIgnoreCase(newEmail))
                throw new DuplicateResourceException("User", "email", newEmail);
            user.setEmail(newEmail);
        }
        if (request.getFullName() != null) {
            if (request.getFullName().isBlank()) throw new BadRequestException("Full name cannot be blank");
            user.setFullName(request.getFullName().trim());
        }
        if (request.getPhone() != null) user.setPhone(request.getPhone().isBlank() ? null : request.getPhone().trim());
        if (request.getProfileImage() != null)
            user.setProfileImage(request.getProfileImage().isBlank() ? null : request.getProfileImage().trim());
        if (request.getStatus() != null) user.setStatus(request.getStatus());
        if (request.getRoles() != null) user.setRoles(resolveRoles(request.getRoles()));
        User saved = userRepository.saveAndFlush(user);
        auditLogService.record(actor, "USER_UPDATED", "User", id, "Account details updated");
        return UserResponse.from(saved);
    }

    private UserResponse createAccount(UserCreateRequest request, Set<String> roles) {
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("User", "email", email);
        }

        User user = new User();
        user.setFullName(request.getFullName().trim());
        user.setEmail(email);
        user.setPhone(request.getPhone() == null ? null : request.getPhone().trim());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRoles(resolveRoles(roles));
        return UserResponse.from(userRepository.save(user));
    }

    private Set<Role> resolveRoles(Set<String> names) {
        if (names == null || names.isEmpty()) throw new BadRequestException("At least one role is required");
        return names.stream().map(name -> name.trim().toUpperCase(Locale.ROOT)).distinct()
                .map(name -> roleRepository.findByName(name)
                        .orElseThrow(() -> new ResourceNotFoundException("Role", "name", name)))
                .collect(Collectors.toSet());
    }
}
