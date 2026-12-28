package org.example;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.address.repository.AddressRepository;
import org.example.brand.repository.BrandRepository;
import org.example.category.repository.CategoryRepository;
import org.example.inventory.repository.InventoryRepository;
import org.example.product.repository.ProductRepository;
import org.example.product.repository.ProductVariantRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = EstoreApplication.class, properties = {
        "estore.security.enabled=true",
        "JWT_SECRET=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "spring.datasource.url=jdbc:h2:mem:api-completion;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.flyway.target=3",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.security.oauth2.resourceserver.jwt.issuer-uri=http://localhost:8180/realms/estore-realm",
        "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:8180/realms/estore-realm/protocol/openid-connect/certs"
})
@AutoConfigureMockMvc
class ApiCompletionIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private AddressRepository addressRepository;
    @Autowired private BrandRepository brandRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private ProductVariantRepository variantRepository;
    @Autowired private InventoryRepository inventoryRepository;

    @BeforeEach
    void resetDatabase() {
        jdbcTemplate.update("DELETE FROM audit_logs");
        jdbcTemplate.update("DELETE FROM notifications");
        jdbcTemplate.update("DELETE FROM return_items");
        jdbcTemplate.update("DELETE FROM returns");
        jdbcTemplate.update("DELETE FROM warranties");
        jdbcTemplate.update("DELETE FROM payments");
        jdbcTemplate.update("DELETE FROM order_status_history");
        jdbcTemplate.update("DELETE FROM order_items");
        jdbcTemplate.update("DELETE FROM orders");
        jdbcTemplate.update("DELETE FROM purchase_items");
        jdbcTemplate.update("DELETE FROM purchases");
        jdbcTemplate.update("DELETE FROM stock_adjustments");
        jdbcTemplate.update("DELETE FROM cart_items");
        jdbcTemplate.update("DELETE FROM carts");
        jdbcTemplate.update("DELETE FROM inventories");
        jdbcTemplate.update("DELETE FROM product_images");
        jdbcTemplate.update("DELETE FROM product_variants");
        jdbcTemplate.update("DELETE FROM products");
        jdbcTemplate.update("DELETE FROM brands");
        jdbcTemplate.update("DELETE FROM categories");
        jdbcTemplate.update("DELETE FROM addresses");
        jdbcTemplate.update("DELETE FROM user_roles");
        jdbcTemplate.update("DELETE FROM users");
    }

    @Test
    void addressCrudSupportsGetUpdateDefaultToggleDeleteAndOwnershipIsolation() throws Exception {
        RequestPostProcessor userA = jwt("sub-a", "a@example.com", "Alice", "User", "ROLE_USER");
        RequestPostProcessor userB = jwt("sub-b", "b@example.com", "Bob", "User", "ROLE_USER");

        mockMvc.perform(post("/api/v1/users/me").with(userA)).andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/users/me").with(userB)).andExpect(status().isCreated());

        long addr1 = extractId(mockMvc.perform(post("/api/v1/addresses").with(userA)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"fullName":"Alice Home","phone":"012111222","province":"Phnom Penh"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.default").value(true))
                .andReturn().getResponse().getContentAsString());

        long addr2 = extractId(mockMvc.perform(post("/api/v1/addresses").with(userA)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"fullName":"Alice Office","phone":"012333444","province":"Siem Reap"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.default").value(false))
                .andReturn().getResponse().getContentAsString());

        mockMvc.perform(get("/api/v1/addresses/me/" + addr1).with(userB))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/v1/addresses/me/" + addr1).with(userB))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/v1/addresses/me/" + addr2).with(userA)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"fullName":"Alice HQ","default":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Alice HQ"))
                .andExpect(jsonPath("$.data.default").value(true));

        mockMvc.perform(get("/api/v1/addresses/me/" + addr1).with(userA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.default").value(false));

        mockMvc.perform(delete("/api/v1/addresses/me/" + addr2).with(userA))
                .andExpect(status().isOk());

        assertFalse(addressRepository.existsById(addr2));
        mockMvc.perform(get("/api/v1/addresses/me/" + addr1).with(userA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.default").value(true));
    }

    @Test
    void deletingUnusedProductAndVariantCleansUpAutoCreatedInventoryAndProtectsReferencedCatalog() throws Exception {
        RequestPostProcessor admin = jwt("admin-sub", "admin@example.com", "Admin", "User", "ROLE_ADMIN");
        RequestPostProcessor customer = jwt("cust-sub", "cust@example.com", "Cust", "User", "ROLE_USER");

        mockMvc.perform(post("/api/v1/users/me").with(admin)).andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/users/me").with(customer)).andExpect(status().isCreated());

        long categoryId = extractId(mockMvc.perform(post("/api/v1/categories").with(admin)
                        .contentType(APPLICATION_JSON)
                        .content("{\"name\":\"Tablets\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());

        long brandId = extractId(mockMvc.perform(post("/api/v1/brands").with(admin)
                        .contentType(APPLICATION_JSON)
                        .content("{\"name\":\"TabBrand\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());

        String productJson = """
                {
                  "categoryId": %d,
                  "brandId": %d,
                  "name": "Tab Pro",
                  "sku": "TAB-PRO",
                  "costPrice": 200.00,
                  "price": 350.00,
                  "warrantyMonths": 12,
                  "variants": [
                    {"sku": "TAB-PRO-64", "color": "Gray", "storage": "64GB", "price": 350.00},
                    {"sku": "TAB-PRO-128", "color": "Silver", "storage": "128GB", "price": 420.00}
                  ]
                }
                """.formatted(categoryId, brandId);

        long productId = extractId(mockMvc.perform(post("/api/v1/products").with(admin)
                        .contentType(APPLICATION_JSON)
                        .content(productJson))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());

        assertEquals(2, inventoryRepository.count());

        // Brand and category cannot be deleted while referenced by product
        mockMvc.perform(delete("/api/v1/brands/" + brandId).with(admin))
                .andExpect(status().isBadRequest());
        mockMvc.perform(delete("/api/v1/categories/" + categoryId).with(admin))
                .andExpect(status().isBadRequest());

        // Add variant to cart, clear cart, then delete variant cleanly (auto-created inventory is cleaned up)
        long firstVariantId = variantRepository.findByProductIdOrderByIdAsc(productId).get(0).getId();
        mockMvc.perform(post("/api/v1/cart/items").with(customer)
                        .contentType(APPLICATION_JSON)
                        .content("{\"variantId\":" + firstVariantId + ",\"quantity\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalQuantity").value(1));

        mockMvc.perform(delete("/api/v1/cart/me").with(customer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalQuantity").value(0));

        mockMvc.perform(delete("/api/v1/products/" + productId + "/variants/" + firstVariantId).with(admin))
                .andExpect(status().isOk());
        assertEquals(1, inventoryRepository.count());

        // Deleting whole product cleans up remaining variant + inventory
        mockMvc.perform(delete("/api/v1/products/" + productId).with(admin))
                .andExpect(status().isOk());
        assertEquals(0, productRepository.count());
        assertEquals(0, inventoryRepository.count());

        // Now brand and category can be deleted cleanly
        mockMvc.perform(delete("/api/v1/brands/" + brandId).with(admin))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/v1/categories/" + categoryId).with(admin))
                .andExpect(status().isOk());
        assertEquals(0, brandRepository.count());
        assertEquals(0, categoryRepository.count());
    }

    @Test
    void globalExceptionHandlerReturnsCleanClientErrorsInsteadOf500() throws Exception {
        RequestPostProcessor admin = jwt("admin-sub", "admin@example.com", "Admin", "User", "ROLE_ADMIN");
        mockMvc.perform(post("/api/v1/users/me").with(admin)).andExpect(status().isCreated());

        // Missing Idempotency-Key header -> 400
        mockMvc.perform(post("/api/v1/purchases/receive").with(admin)
                        .contentType(APPLICATION_JSON)
                        .content("{\"supplierId\":1,\"items\":[{\"variantId\":1,\"quantity\":1,\"costPrice\":10.00}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Missing required header: Idempotency-Key"));

        // Invalid path variable constraint -> 400
        mockMvc.perform(get("/api/v1/products/0"))
                .andExpect(status().isBadRequest());

        // Missing required query param -> 400
        mockMvc.perform(get("/api/v1/promotions/validate"))
                .andExpect(status().isBadRequest());

        // Unsupported HTTP method -> 405
        mockMvc.perform(delete("/api/v1/admin/reports/dashboard").with(admin))
                .andExpect(status().isMethodNotAllowed());

        // Legacy login with Keycloak user (null password) -> 401 (not 500)
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(APPLICATION_JSON)
                        .content("{\"email\":\"admin@example.com\",\"password\":\"anything\"}"))
                .andExpect(status().isUnauthorized());
    }

    private long extractId(String json) throws Exception {
        return objectMapper.readTree(json).path("data").path("id").asLong();
    }

    private RequestPostProcessor jwt(
            String subject, String email, String givenName, String familyName, String authority) {
        return SecurityMockMvcRequestPostProcessors.jwt().jwt(jwt -> jwt
                        .subject(subject)
                        .claim("email", email)
                        .claim("given_name", givenName)
                        .claim("family_name", familyName))
                .authorities(new SimpleGrantedAuthority(authority));
    }
}
