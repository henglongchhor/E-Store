package org.example.report.service;

import org.example.report.dto.response.DashboardResponse;
import org.example.report.dto.response.InventoryReportResponse;
import org.example.report.dto.response.SalesReportResponse;

import java.time.LocalDate;

public interface ReportService {
    DashboardResponse getDashboard();

    SalesReportResponse getSalesReport(LocalDate from, LocalDate to);

    InventoryReportResponse getInventoryReport();

    byte[] getSalesReportPdf(LocalDate from, LocalDate to);
}
