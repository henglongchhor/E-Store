package org.example.user.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.Set;

@Getter @Setter
public class ManagedUserCreateRequest {
    @NotNull @Valid
    private UserCreateRequest user;
    @NotEmpty
    private Set<@NotBlank @Size(max = 30) String> roles;
}
