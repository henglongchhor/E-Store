package org.example.user.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserProfileUpdateRequest {

    @Size(max = 20)
    private String phone;

    @Size(max = 2000)
    private String profileImage;
}
