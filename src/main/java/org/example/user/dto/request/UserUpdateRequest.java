package org.example.user.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.example.user.entity.UserStatus;

import java.util.Set;

@Getter @Setter
public class UserUpdateRequest {
    @Size(max = 100)
    private String fullName;
    @Email @Size(max = 150)
    private String email;
    @Size(max = 20)
    private String phone;
    @Size(max = 2000)
    private String profileImage;
    private UserStatus status;
    private Set<@NotBlank @Size(max = 30) String> roles;
}
