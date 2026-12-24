package org.example.returns.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter @Setter
public class ReturnCreateRequest {
    @NotNull @Positive
    private Long orderId;
    @NotBlank @Size(max = 500)
    private String reason;
    @NotEmpty @Valid
    private List<ReturnItemRequest> items;
}
