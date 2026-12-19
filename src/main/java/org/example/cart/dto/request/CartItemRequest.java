package org.example.cart.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CartItemRequest {

    @NotNull
    @Positive
    private Long variantId;

    @NotNull
    @Positive
    private Integer quantity;
}
