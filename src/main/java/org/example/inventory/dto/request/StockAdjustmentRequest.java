package org.example.inventory.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.example.inventory.entity.StockAdjustmentType;

@Getter
@Setter
@NoArgsConstructor
public class StockAdjustmentRequest {

    @NotNull
    @Positive
    private Long variantId;

    @NotNull
    @PositiveOrZero
    private Integer quantity;

    @NotNull
    private StockAdjustmentType type;

    @Size(max = 2000)
    private String reason;
}
