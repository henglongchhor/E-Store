package org.example.report.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Builder
public class SalesReportResponse {

    private LocalDate from;
    private LocalDate to;
    private long deliveredOrders;
    private BigDecimal revenue;
    private BigDecimal costOfGoods;
    private BigDecimal grossProfit;
}
