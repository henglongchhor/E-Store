package org.example.user.service;

import org.example.role.entity.Role;
import org.example.role.repository.RoleRepository;
import org.example.audit.service.AuditLogService;
import org.example.user.dto.request.UserCreateRequest;
import org.example.user.dto.response.UserResponse;
import org.example.user.entity.User;
import org.example.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserServiceImplTest {

    @Test
    void registersCustomerWithNormalizedEmailAndEncodedPassword() {
        UserRepository userRepository = mock(UserRepository.class);
        RoleRepository roleRepository = mock(RoleRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        AuditLogService auditLogService = mock(AuditLogService.class);
        Role customerRole = new Role("CUSTOMER");
        when(userRepository.existsByEmailIgnoreCase("user@example.com")).thenReturn(false);
        when(roleRepository.findByName("CUSTOMER")).thenReturn(Optional.of(customerRole));
        when(passwordEncoder.encode("password123")).thenReturn("encoded-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        UserServiceImpl service = new UserServiceImpl(
                userRepository, roleRepository, passwordEncoder, auditLogService, mock(TransactionTemplate.class));
        UserCreateRequest request = new UserCreateRequest();
        request.setFullName(" User Name ");
        request.setEmail(" USER@Example.com ");
        request.setPassword("password123");

        UserResponse response = service.register(request);

        assertEquals("user@example.com", response.getEmail());
        assertEquals("User Name", response.getFullName());
        assertTrue(response.getRoles().contains("CUSTOMER"));
        verify(passwordEncoder).encode("password123");
    }
}
