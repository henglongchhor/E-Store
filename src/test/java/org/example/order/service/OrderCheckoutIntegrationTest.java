package org.example.order.service;

import org.example.address.entity.Address;
import org.example.address.repository.AddressRepository;
import org.example.brand.entity.Brand;
import org.example.brand.repository.BrandRepository;
import org.example.cart.entity.Cart;
import org.example.cart.entity.CartItem;
import org.example.cart.repository.CartRepository;
import org.example.category.entity.Category;
import org.example.category.repository.CategoryRepository;
import org.example.inventory.entity.Inventory;
import org.example.inventory.repository.InventoryRepository;
import org.example.order.dto.request.OrderCreateRequest;
import org.example.order.entity.OrderStatus;
import org.example.order.repository.OrderRepository;
import org.example.order.repository.OrderStatusHistoryRepository;
import org.example.payment.entity.PaymentMethod;
import org.example.product.entity.Product;
import org.example.product.entity.ProductVariant;
import org.example.product.repository.ProductRepository;
import org.example.product.repository.ProductVariantRepository;
import org.example.user.entity.User;
import org.example.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:checkout;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.flyway.target=3",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=validate",
        "JWT_SECRET=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "JWT_EXPIRATION_SECONDS=3600"
})
class OrderCheckoutIntegrationTest {

    @Autowired private OrderService orderService;
    @Autowired private UserRepository userRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private BrandRepository brandRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private ProductVariantRepository variantRepository;
    @Autowired private InventoryRepository inventoryRepository;
    @Autowired private AddressRepository addressRepository;
    @Autowired private CartRepository cartRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private OrderStatusHistoryRepository historyRepository;

    @Test
    @Transactional
    void checkoutPersistsOrderHistoryAndPaymentAndDecrementsStock() {
        User user = new User();
        user.setFullName("Customer");
        user.setEmail("checkout@example.com");
        user.setPassword("encoded-password");
        user = userRepository.save(user);

        Category category = new Category();
        category.setName("Phones");
        category = categoryRepository.save(category);
        Brand brand = new Brand();
        brand.setName("Example");
        brand = brandRepository.save(brand);
        Product product = new Product();
        product.setCategory(category);
        product.setBrand(brand);
        product.setName("Test phone");
        product.setSku("TEST-PHONE");
        product.setCostPrice(new BigDecimal("50.00"));
        product.setPrice(new BigDecimal("80.00"));
        product = productRepository.save(product);
        ProductVariant variant = new ProductVariant();
        variant.setProduct(product);
        variant.setSku("TEST-PHONE-BLACK");
        variant.setPrice(new BigDecimal("80.00"));
        variant = variantRepository.save(variant);
        Inventory inventory = new Inventory();
        inventory.setVariant(variant);
        inventory.setQuantity(5);
        inventoryRepository.save(inventory);

        Address address = new Address();
        address.setUser(user);
        address.setFullName("Customer");
        address.setPhone("123456789");
        address = addressRepository.save(address);
        Cart cart = new Cart();
        cart.setUser(user);
        cart = cartRepository.save(cart);
        CartItem cartItem = new CartItem();
        cartItem.setVariant(variant);
        cartItem.setQuantity(2);
        cart.addItem(cartItem);
        cartRepository.save(cart);

        OrderCreateRequest request = new OrderCreateRequest();
        request.setAddressId(address.getId());
        request.setPaymentMethod(PaymentMethod.CASH_ON_DELIVERY);

        var response = orderService.checkout(user, request);

        assertEquals(OrderStatus.PENDING.name(), response.getStatus());
        assertEquals(new BigDecimal("160.00"), response.getTotalAmount());
        assertEquals(3, inventoryRepository.findByVariantId(variant.getId()).orElseThrow().getQuantity());
        assertEquals(0, cartRepository.findByUserId(user.getId()).orElseThrow().getItems().size());
        assertEquals(1, orderRepository.count());
        assertEquals(1, historyRepository.findByOrderIdOrderByCreatedAtAsc(response.getId()).size());
    }
}
