package org.example.config;

import lombok.RequiredArgsConstructor;
import org.example.role.entity.Role;
import org.example.role.repository.RoleRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
public class RoleInitializer implements ApplicationRunner {

    private final RoleRepository roleRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        List.of("ADMIN", "STAFF", "CASHIER", "CUSTOMER").forEach(name ->
                roleRepository.findByName(name).orElseGet(() -> roleRepository.save(new Role(name))));
    }
}
