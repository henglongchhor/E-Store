package org.example.report.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class InventoryReportResponse {

    private long trackedVariants;
    private long lowStockVariants;
    private long unitsOnHand;
    private BigDecimal inventoryCostValue;
}
