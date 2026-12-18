package org.example.report.service;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import org.example.common.exception.BadRequestException;
import org.example.inventory.entity.Inventory;
import org.example.inventory.repository.InventoryRepository;
import org.example.order.entity.OrderStatus;
import org.example.order.repository.OrderRepository;
import org.example.product.repository.ProductRepository;
import org.example.report.dto.response.DashboardResponse;
import org.example.report.dto.response.InventoryReportResponse;
import org.example.report.dto.response.SalesReportResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportServiceImpl implements ReportService {

    private final OrderRepository orderRepository;
    private final InventoryRepository inventoryRepository;
    private final ProductRepository productRepository;

    @Override
    public DashboardResponse getDashboard() {
        LocalDate today = LocalDate.now();
        SalesReportResponse monthSales = getSalesReport(today.withDayOfMonth(1), today);
        InventoryReportResponse stock = getInventoryReport();
        return DashboardResponse.builder()
                .products(productRepository.count())
                .totalOrders(orderRepository.count())
                .deliveredOrders(orderRepository.countByOrderStatus(OrderStatus.DELIVERED))
                .monthToDateRevenue(monthSales.getRevenue())
                .inventoryUnits(stock.getUnitsOnHand())
                .lowStockVariants(stock.getLowStockVariants())
                .build();
    }

    @Override
    public SalesReportResponse getSalesReport(LocalDate from, LocalDate to) {
        LocalDate endDate = to == null ? LocalDate.now() : to;
        LocalDate startDate = from == null ? endDate.minusDays(29) : from;
        if (startDate.isAfter(endDate)) {
            throw new BadRequestException("Report start date must not be after end date");
        }

        var start = startDate.atStartOfDay();
        var exclusiveEnd = endDate.plusDays(1).atStartOfDay();
        BigDecimal revenue = orderRepository.sumRevenueByStatusAndCreatedAtRange(
                OrderStatus.DELIVERED, start, exclusiveEnd);
        BigDecimal cost = orderRepository.sumCostByStatusAndCreatedAtRange(
                OrderStatus.DELIVERED, start, exclusiveEnd);
        return SalesReportResponse.builder()
                .from(startDate)
                .to(endDate)
                .deliveredOrders(orderRepository.countByStatusAndCreatedAtRange(
                        OrderStatus.DELIVERED, start, exclusiveEnd))
                .revenue(revenue)
                .costOfGoods(cost)
                .grossProfit(revenue.subtract(cost))
                .build();
    }

    @Override
    public InventoryReportResponse getInventoryReport() {
        List<Inventory> inventory = inventoryRepository.findAllWithVariant();
        long units = 0;
        long lowStock = 0;
        BigDecimal value = BigDecimal.ZERO;
        for (Inventory item : inventory) {
            units += item.getQuantity();
            if (item.getQuantity() <= item.getLowStockThreshold()) {
                lowStock++;
            }
            value = value.add(item.getVariant().getProduct().getCostPrice()
                    .multiply(BigDecimal.valueOf(item.getQuantity())));
        }
        return InventoryReportResponse.builder()
                .trackedVariants(inventory.size())
                .lowStockVariants(lowStock)
                .unitsOnHand(units)
                .inventoryCostValue(value)
                .build();
    }

    @Override
    public byte[] getSalesReportPdf(LocalDate from, LocalDate to) {
        SalesReportResponse report = getSalesReport(from, to);
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Document document = new Document();
            PdfWriter.getInstance(document, output);
            document.open();
            document.add(new Paragraph("E-Store Sales and Gross Profit Report"));
            document.add(new Paragraph("Period: " + report.getFrom() + " to " + report.getTo()));
            document.add(new Paragraph(" "));
            PdfPTable table = new PdfPTable(2);
            table.setWidthPercentage(100);
            table.addCell(new Phrase("Delivered orders"));
            table.addCell(new Phrase(Long.toString(report.getDeliveredOrders())));
            table.addCell(new Phrase("Revenue (USD)"));
            table.addCell(new Phrase(report.getRevenue().toPlainString()));
            table.addCell(new Phrase("Cost of goods (USD)"));
            table.addCell(new Phrase(report.getCostOfGoods().toPlainString()));
            table.addCell(new Phrase("Gross profit (USD)"));
            table.addCell(new Phrase(report.getGrossProfit().toPlainString()));
            document.add(table);
            document.close();
            return output.toByteArray();
        } catch (DocumentException ex) {
            throw new IllegalStateException("Could not generate the sales report PDF", ex);
        } catch (java.io.IOException ex) {
            throw new IllegalStateException("Could not write the sales report PDF", ex);
        }
    }
}
