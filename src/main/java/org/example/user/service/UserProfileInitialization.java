package org.example.user.service;

import org.example.user.dto.response.UserResponse;

public record UserProfileInitialization(UserResponse profile, boolean created) {
}
