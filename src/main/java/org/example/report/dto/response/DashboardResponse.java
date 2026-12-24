package org.example.report.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class DashboardResponse {

    private long products;
    private long totalOrders;
    private long deliveredOrders;
    private BigDecimal monthToDateRevenue;
    private long inventoryUnits;
    private long lowStockVariants;
}
