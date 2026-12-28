package org.example.report.service;

import org.example.common.exception.BadRequestException;
import org.example.inventory.entity.Inventory;
import org.example.inventory.repository.InventoryRepository;
import org.example.order.entity.OrderStatus;
import org.example.order.repository.OrderRepository;
import org.example.product.entity.Product;
import org.example.product.entity.ProductVariant;
import org.example.product.repository.ProductRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ReportServiceImplTest {

    @Test
    void salesReportRejectsInvertedDateRange() {
        ReportServiceImpl service = new ReportServiceImpl(
                mock(OrderRepository.class), mock(InventoryRepository.class), mock(ProductRepository.class));

        assertThrows(BadRequestException.class,
                () -> service.getSalesReport(LocalDate.of(2026, 5, 10), LocalDate.of(2026, 5, 1)));
    }

    @Test
    void salesAndInventoryReportsCalculateGrossProfitAndStockValuation() {
        OrderRepository orderRepository = mock(OrderRepository.class);
        InventoryRepository inventoryRepository = mock(InventoryRepository.class);
        ProductRepository productRepository = mock(ProductRepository.class);
        ReportServiceImpl service = new ReportServiceImpl(orderRepository, inventoryRepository, productRepository);

        when(orderRepository.countByStatusAndCreatedAtRange(eq(OrderStatus.DELIVERED), any(), any())).thenReturn(3L);
        when(orderRepository.sumRevenueByStatusAndCreatedAtRange(eq(OrderStatus.DELIVERED), any(), any()))
                .thenReturn(new BigDecimal("1500.00"));
        when(orderRepository.sumCostByStatusAndCreatedAtRange(eq(OrderStatus.DELIVERED), any(), any()))
                .thenReturn(new BigDecimal("950.00"));

        var sales = service.getSalesReport(LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 10));
        assertEquals(3L, sales.getDeliveredOrders());
        assertEquals(new BigDecimal("550.00"), sales.getGrossProfit());

        Product product = new Product();
        product.setCostPrice(new BigDecimal("100.00"));
        ProductVariant variant = new ProductVariant();
        variant.setProduct(product);
        Inventory low = new Inventory();
        low.setVariant(variant);
        low.setQuantity(2);
        low.setLowStockThreshold(5);
        when(inventoryRepository.findAllWithVariant()).thenReturn(List.of(low));

        var inventory = service.getInventoryReport();
        assertEquals(1, inventory.getTrackedVariants());
        assertEquals(1, inventory.getLowStockVariants());
        assertEquals(2, inventory.getUnitsOnHand());
        assertEquals(new BigDecimal("200.00"), inventory.getInventoryCostValue());
    }
}
