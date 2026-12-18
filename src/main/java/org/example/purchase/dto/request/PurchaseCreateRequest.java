package org.example.purchase.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class PurchaseCreateRequest {

    @NotNull
    @Positive
    private Long supplierId;

    @NotEmpty
    private List<@Valid PurchaseItemRequest> items;
}
