package org.example.cart.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class CartLineResponse {

    private Long variantId;
    private String sku;
    private String productName;
    private String color;
    private String storage;
    private int quantity;
    private BigDecimal unitPrice;
    private BigDecimal lineTotal;
}
