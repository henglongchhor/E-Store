package org.example.user;

import org.example.address.entity.Address;
import org.example.EstoreApplication;
import org.example.address.repository.AddressRepository;
import org.example.brand.entity.Brand;
import org.example.brand.repository.BrandRepository;
import org.example.cart.entity.Cart;
import org.example.cart.entity.CartItem;
import org.example.cart.repository.CartRepository;
import org.example.category.entity.Category;
import org.example.category.repository.CategoryRepository;
import org.example.order.entity.Order;
import org.example.order.repository.OrderRepository;
import org.example.product.entity.Product;
import org.example.product.entity.ProductVariant;
import org.example.product.repository.ProductRepository;
import org.example.product.repository.ProductVariantRepository;
import org.example.user.dto.request.UserCreateRequest;
import org.example.user.entity.User;
import org.example.user.repository.UserRepository;
import org.example.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = EstoreApplication.class, properties = {
        "estore.security.enabled=true",
        "JWT_SECRET=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "spring.datasource.url=jdbc:h2:mem:user-profile;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.flyway.target=3",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.security.oauth2.resourceserver.jwt.issuer-uri=http://localhost:8180/realms/estore-realm",
        "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:8180/realms/estore-realm/protocol/openid-connect/certs"
})
@AutoConfigureMockMvc
class UserProfileIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AddressRepository addressRepository;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private BrandRepository brandRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductVariantRepository variantRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void clearUsers() {
        jdbcTemplate.update("DELETE FROM audit_logs");
        jdbcTemplate.update("DELETE FROM promotions");
        jdbcTemplate.update("DELETE FROM order_status_history");
        jdbcTemplate.update("DELETE FROM order_items");
        jdbcTemplate.update("DELETE FROM payments");
        jdbcTemplate.update("DELETE FROM warranties");
        jdbcTemplate.update("DELETE FROM orders");
        jdbcTemplate.update("DELETE FROM cart_items");
        jdbcTemplate.update("DELETE FROM carts");
        jdbcTemplate.update("DELETE FROM addresses");
        jdbcTemplate.update("DELETE FROM user_roles");
        jdbcTemplate.update("DELETE FROM users");
    }

    @Test
    void profileEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(post("/api/v1/users/me"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(patch("/api/v1/users/me").contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void profileIntegrationPreservesPublicCatalogAndAdminAuthorization() throws Exception {
        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/brands"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/users/admin").with(jwt(
                        "customer-subject", "customer@example.com", "Customer", "User")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/users/admin").with(jwt(
                        "admin-subject", "admin@example.com", "Admin", "User", "ROLE_ADMIN")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/inventory").with(jwt(
                        "customer-subject", "customer@example.com", "Customer", "User")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/inventory").with(jwt(
                        "admin-subject", "admin@example.com", "Admin", "User", "ROLE_ADMIN")))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/promotions")
                        .with(jwt("customer-subject", "customer@example.com", "Customer", "User"))
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "FORBIDDEN",
                                  "name": "Forbidden promotion",
                                  "discountType": "FIXED",
                                  "discountValue": 1.00,
                                  "minimumSpend": 0,
                                  "active": true
                                }
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void createsThenReturnsTheSameProfileForRepeatedSubject() throws Exception {
        mockMvc.perform(post("/api/v1/users/me").with(jwt(
                        "subject-1", "profile@example.com", "First", "User")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.email").value("profile@example.com"))
                .andExpect(jsonPath("$.data.fullName").value("First User"))
                .andExpect(jsonPath("$.data.roles[0]").value("CUSTOMER"));

        Long userId = userRepository.findByKeycloakId("subject-1").orElseThrow().getId();
        User createdUser = userRepository.findByKeycloakId("subject-1").orElseThrow();
        assertEquals("subject-1", createdUser.getKeycloakId());
        assertNull(createdUser.getPassword());

        mockMvc.perform(post("/api/v1/users/me").with(jwt(
                        "subject-1", "profile@example.com", "Changed", "Name")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(userId))
                .andExpect(jsonPath("$.data.fullName").value("First User"));

        assertEquals(1, userRepository.count());
    }

    @Test
    void concurrentFirstRequestsForTheSameSubjectCreateOnlyOneProfile() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            var first = executor.submit(() -> initializeConcurrently(ready, start));
            var second = executor.submit(() -> initializeConcurrently(ready, start));
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();

            var firstResult = first.get(10, TimeUnit.SECONDS);
            var secondResult = second.get(10, TimeUnit.SECONDS);
            assertTrue(firstResult.created() ^ secondResult.created());
            assertEquals(firstResult.profile().getId(), secondResult.profile().getId());
            assertEquals(1, userRepository.count());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void getRequiresAnInitializedProfile() throws Exception {
        mockMvc.perform(get("/api/v1/users/me").with(jwt(
                        "missing-profile", "missing@example.com", "Missing", "User")))
                .andExpect(status().isNotFound());
    }

    @Test
    void patchChangesOnlyPermittedFieldsForTheAuthenticatedSubject() throws Exception {
        mockMvc.perform(post("/api/v1/users/me").with(jwt(
                        "subject-a", "a@example.com", "User", "A")))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/users/me").with(jwt(
                        "subject-b", "b@example.com", "User", "B")))
                .andExpect(status().isCreated());

        mockMvc.perform(patch("/api/v1/users/me")
                        .with(jwt("subject-a", "a@example.com", "User", "A"))
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "phone": " 123456 ",
                                  "profileImage": " https://example.com/profile.png ",
                                  "email": "attacker@example.com",
                                  "keycloakId": "subject-b",
                                  "status": "SUSPENDED",
                                  "roles": ["ADMIN"],
                                  "password": "new-password"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.phone").value("123456"))
                .andExpect(jsonPath("$.data.profileImage").value("https://example.com/profile.png"))
                .andExpect(jsonPath("$.data.email").value("a@example.com"));

        User userA = userRepository.findByKeycloakId("subject-a").orElseThrow();
        User userB = userRepository.findByKeycloakId("subject-b").orElseThrow();
        assertEquals("subject-a", userA.getKeycloakId());
        assertEquals("ACTIVE", userA.getStatus().name());
        assertEquals("CUSTOMER", userA.getRoles().iterator().next().getName());
        assertNull(userA.getPassword());
        assertEquals("b@example.com", userB.getEmail());
        assertNull(userB.getPhone());

        mockMvc.perform(get("/api/v1/users/me").with(jwt(
                        "subject-a", "a@example.com", "User", "A")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(userA.getId()));
    }

    @Test
    void keycloakSubjectsResolveProfilesAndIsolateAddressCartAndOrderOwnership() throws Exception {
        mockMvc.perform(post("/api/v1/users/me").with(jwt(
                        "subject-a", "a@example.com", "User", "A")))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/users/me").with(jwt(
                        "subject-b", "b@example.com", "User", "B")))
                .andExpect(status().isCreated());

        User userA = userRepository.findByKeycloakId("subject-a").orElseThrow();
        User userB = userRepository.findByKeycloakId("subject-b").orElseThrow();
        Address addressA = addressRepository.save(address(userA, "A address"));
        Address addressB = addressRepository.save(address(userB, "B address"));

        Cart cartA = new Cart();
        cartA.setUser(userA);
        cartA = cartRepository.saveAndFlush(cartA);
        Cart cartB = new Cart();
        cartB.setUser(userB);
        cartB = cartRepository.saveAndFlush(cartB);

        Category category = new Category();
        category.setName("Ownership test category");
        category = categoryRepository.save(category);
        Brand brand = new Brand();
        brand.setName("Ownership test brand");
        brand = brandRepository.save(brand);
        Product product = new Product();
        product.setCategory(category);
        product.setBrand(brand);
        product.setName("Ownership test product");
        product.setSku("OWNERSHIP-TEST-PRODUCT");
        product.setCostPrice(new java.math.BigDecimal("1.00"));
        product.setPrice(new java.math.BigDecimal("2.00"));
        product = productRepository.save(product);
        ProductVariant variant = new ProductVariant();
        variant.setProduct(product);
        variant.setSku("OWNERSHIP-TEST-VARIANT");
        variant.setPrice(new java.math.BigDecimal("2.00"));
        variant = variantRepository.save(variant);
        CartItem cartItemB = new CartItem();
        cartItemB.setVariant(variant);
        cartItemB.setQuantity(2);
        cartB.addItem(cartItemB);
        cartRepository.saveAndFlush(cartB);

        Order orderA = order(userA, addressA, "ORDER-OWNER-A");
        Order orderB = order(userB, addressB, "ORDER-OWNER-B");
        orderA = orderRepository.saveAndFlush(orderA);
        orderB = orderRepository.saveAndFlush(orderB);

        mockMvc.perform(get("/api/v1/addresses/me").with(jwt(
                        "subject-a", "a@example.com", "User", "A")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value(addressA.getId()));
        mockMvc.perform(get("/api/v1/cart/me").with(jwt(
                        "subject-a", "a@example.com", "User", "A")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(cartA.getId()))
                .andExpect(jsonPath("$.data.totalQuantity").value(0));
        mockMvc.perform(patch("/api/v1/cart/items/" + variant.getId() + "?quantity=5").with(jwt(
                        "subject-a", "a@example.com", "User", "A")))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/orders/me").with(jwt(
                        "subject-a", "a@example.com", "User", "A")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].orderNumber").value("ORDER-OWNER-A"));
        mockMvc.perform(get("/api/v1/orders/me/" + orderB.getId()).with(jwt(
                        "subject-a", "a@example.com", "User", "A")))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/v1/orders/me/" + orderB.getId() + "/cancel").with(jwt(
                        "subject-a", "a@example.com", "User", "A")))
                .andExpect(status().isNotFound());

        assertEquals(2, cartRepository.findByUserId(userB.getId()).orElseThrow()
                .getItems().get(0).getQuantity());
        assertEquals(org.example.order.entity.OrderStatus.PENDING,
                orderRepository.findById(orderB.getId()).orElseThrow().getOrderStatus());
    }

    @Test
    void addressCreationAlwaysUsesTheAuthenticatedProfile() throws Exception {
        mockMvc.perform(post("/api/v1/users/me").with(jwt(
                        "subject-a", "a@example.com", "User", "A")))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/users/me").with(jwt(
                        "subject-b", "b@example.com", "User", "B")))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/addresses")
                        .with(jwt("subject-a", "a@example.com", "User", "A"))
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "A created this",
                                  "phone": "123456789",
                                  "province": "Province A",
                                  "district": "District A",
                                  "commune": "Commune A",
                                  "street": "Street A",
                                  "houseNumber": "1"
                                }
                                """))
                .andExpect(status().isCreated());

        assertEquals(1, addressRepository.findByUserIdOrderByIsDefaultDescIdAsc(
                userRepository.findByKeycloakId("subject-a").orElseThrow().getId()).size());
        assertEquals(0, addressRepository.findByUserIdOrderByIsDefaultDescIdAsc(
                userRepository.findByKeycloakId("subject-b").orElseThrow().getId()).size());
    }

    @Test
    void adminAuditActorsUseLocalEmailInsteadOfJwtSubject() throws Exception {
        mockMvc.perform(post("/api/v1/users/me").with(jwt(
                        "admin-jwt-subject", "admin@example.com", "Admin", "User", "ROLE_ADMIN")))
                .andExpect(status().isCreated());
        UserCreateRequest request = new UserCreateRequest();
        request.setFullName("Managed User");
        request.setEmail("managed@example.com");
        request.setPassword("password123");
        userService.register(request);
        User managed = userRepository.findByEmailIgnoreCase("managed@example.com").orElseThrow();

        mockMvc.perform(patch("/api/v1/users/admin/" + managed.getId())
                        .with(jwt("admin-jwt-subject", "admin@example.com", "Admin", "User", "ROLE_ADMIN"))
                        .contentType(APPLICATION_JSON)
                        .content("{\"fullName\":\"Managed User Updated\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/promotions")
                        .with(jwt("admin-jwt-subject", "admin@example.com", "Admin", "User", "ROLE_ADMIN"))
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "IDENTITY-TEST",
                                  "name": "Identity test promotion",
                                  "discountType": "FIXED",
                                  "discountValue": 1.00,
                                  "minimumSpend": 0,
                                  "active": true
                                }
                                """))
                .andExpect(status().isCreated());

        assertEquals("admin@example.com", jdbcTemplate.queryForObject(
                "SELECT actor_email FROM audit_logs WHERE action = 'USER_UPDATED'", String.class));
        assertEquals("admin@example.com", jdbcTemplate.queryForObject(
                "SELECT actor_email FROM audit_logs WHERE action = 'PROMOTION_CREATED'", String.class));
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_logs WHERE actor_email = 'admin-jwt-subject'", Integer.class));
    }

    private Order order(User user, Address address, String orderNumber) {
        Order order = new Order();
        order.setUser(user);
        order.setAddress(address);
        order.setOrderNumber(orderNumber);
        order.setSubtotal(new java.math.BigDecimal("10.00"));
        order.setDiscount(java.math.BigDecimal.ZERO);
        order.setDeliveryFee(java.math.BigDecimal.ZERO);
        order.setTotalAmount(new java.math.BigDecimal("10.00"));
        return order;
    }

    @Test
    void emailConflictDoesNotLinkAnExistingLegacyAccount() throws Exception {
        UserCreateRequest request = new UserCreateRequest();
        request.setFullName("Legacy User");
        request.setEmail("legacy@example.com");
        request.setPassword("password123");
        userService.register(request);

        mockMvc.perform(post("/api/v1/users/me").with(jwt(
                        "new-keycloak-subject", "legacy@example.com", "New", "User")))
                .andExpect(status().isConflict());

        User legacyUser = userRepository.findByEmailIgnoreCase("legacy@example.com").orElseThrow();
        assertNull(legacyUser.getKeycloakId());
        assertNotNull(legacyUser.getPassword());
        assertFalse(userRepository.existsByKeycloakId("new-keycloak-subject"));
    }

    @Test
    void keycloakIdIsUniqueAndMultipleLegacyNullIdsAreAllowed() {
        User linked = user("linked@example.com", "subject-linked");
        userRepository.saveAndFlush(linked);

        User duplicateSubject = user("another@example.com", "subject-linked");
        assertThrows(DataIntegrityViolationException.class,
                () -> userRepository.saveAndFlush(duplicateSubject));

        userRepository.saveAndFlush(user("legacy-one@example.com", null));
        userRepository.saveAndFlush(user("legacy-two@example.com", null));
        assertTrue(userRepository.existsByKeycloakId("subject-linked"));
        assertEquals(3, userRepository.count());
    }

    private RequestPostProcessor jwt(String subject, String email, String givenName, String familyName) {
        return jwt(subject, email, givenName, familyName, "ROLE_USER");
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

    private User user(String email, String keycloakId) {
        User user = new User();
        user.setFullName("Test User");
        user.setEmail(email);
        user.setKeycloakId(keycloakId);
        return user;
    }

    private Address address(User user, String fullName) {
        Address address = new Address();
        address.setUser(user);
        address.setFullName(fullName);
        address.setPhone("123456789");
        return address;
    }

    private org.example.user.service.UserProfileInitialization initializeConcurrently(
            CountDownLatch ready, CountDownLatch start) throws InterruptedException {
        ready.countDown();
        assertTrue(start.await(5, TimeUnit.SECONDS));
        return userService.initializeProfile(
                "concurrent-subject", "concurrent@example.com", "Concurrent", "User");
    }
}
