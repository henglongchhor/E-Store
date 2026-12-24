package org.example;

import org.junit.jupiter.api.Test;
import org.example.report.service.ReportService;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.ActiveProfiles;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "estore.security.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:estore;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.flyway.target=3",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=validate"
})
@ActiveProfiles("local")
@AutoConfigureMockMvc
class EstoreApplicationContextTest {

    @Autowired
    private ReportService reportService;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void applicationContextStartsWithCheckoutAndInventoryRepositories() {
    }

    @Test
    void reportQueriesAndPdfExportWorkAgainstAnEmptyDatabase() {
        var report = reportService.getSalesReport(LocalDate.now().minusDays(7), LocalDate.now());

        assertEquals(0, report.getDeliveredOrders());
        assertEquals(0, report.getRevenue().compareTo(java.math.BigDecimal.ZERO));
        assertEquals(0, reportService.getInventoryReport().getTrackedVariants());
        assertTrue(new String(reportService.getSalesReportPdf(null, null), StandardCharsets.ISO_8859_1)
                .startsWith("%PDF-"));
    }

    @Test
    void localDevelopmentModeAllowsRequestsWithoutJwtSecret() throws Exception {
        mockMvc.perform(get("/api/v1/admin/reports/dashboard"))
                .andExpect(status().isOk());
    }

    @Test
    void profileEndpointsRequireJwtEvenInLocalDevelopmentMode() throws Exception {
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/users/me"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(patch("/api/v1/users/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }
}
