package org.example.auth.dto;

import lombok.Builder;
import lombok.Getter;
import org.example.user.dto.response.UserResponse;

@Getter
@Builder
public class AuthResponse {

    private String accessToken;
    private String tokenType;
    private long expiresIn;
    private UserResponse user;
}
