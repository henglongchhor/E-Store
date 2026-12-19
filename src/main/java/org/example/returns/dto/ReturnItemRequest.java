package org.example.returns.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class ReturnItemRequest {
    @NotNull @Positive
    private Long orderItemId;
    @Positive
    private int quantity;
}
