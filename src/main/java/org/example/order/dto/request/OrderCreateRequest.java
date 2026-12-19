package org.example.order.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.example.payment.entity.PaymentMethod;

@Getter
@Setter
@NoArgsConstructor
public class OrderCreateRequest {

    @NotNull
    @Positive
    private Long addressId;

    @NotNull
    private PaymentMethod paymentMethod;

    @Size(max = 50)
    private String promotionCode;
}
