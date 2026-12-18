package org.example.user.service;

import org.example.user.dto.request.UserCreateRequest;
import org.example.user.dto.response.UserResponse;

public interface UserService {
    UserResponse register(UserCreateRequest request);
}
