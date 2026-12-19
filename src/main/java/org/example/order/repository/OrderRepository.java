package org.example.order.repository;

import jakarta.persistence.LockModeType;
import org.example.order.entity.Order;
import org.example.order.entity.OrderStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @EntityGraph(attributePaths = {"user", "address", "items", "items.variant", "items.variant.product", "payment"})
    List<Order> findByUserEmailIgnoreCaseOrderByCreatedAtDesc(String email);

    Page<Order> findByUserEmailIgnoreCase(String email, Pageable pageable);

    @EntityGraph(attributePaths = {"user", "address", "items", "items.variant", "items.variant.product", "payment"})
    Optional<Order> findByIdAndUserEmailIgnoreCase(Long id, String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = :id and lower(o.user.email) = lower(:email)")
    Optional<Order> findByIdAndUserEmailIgnoreCaseForUpdate(
            @Param("id") Long id, @Param("email") String email);

    @EntityGraph(attributePaths = {"user", "address", "items", "items.variant", "items.variant.product", "payment"})
    List<Order> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"user", "address", "items", "items.variant", "items.variant.product", "payment"})
    List<Order> findByOrderStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            OrderStatus status, LocalDateTime from, LocalDateTime to);

    long countByOrderStatus(OrderStatus status);

    @Query("select count(o) from Order o where o.orderStatus = :status " +
            "and o.createdAt >= :from and o.createdAt < :to")
    long countByStatusAndCreatedAtRange(
            @Param("status") OrderStatus status,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    @Query("select coalesce(sum(o.totalAmount), 0) from Order o where o.orderStatus = :status " +
            "and o.createdAt >= :from and o.createdAt < :to")
    BigDecimal sumRevenueByStatusAndCreatedAtRange(
            @Param("status") OrderStatus status,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    @Query("select coalesce(sum(i.costPrice * i.quantity), 0) from OrderItem i " +
            "where i.order.orderStatus = :status and i.order.createdAt >= :from and i.order.createdAt < :to")
    BigDecimal sumCostByStatusAndCreatedAtRange(
            @Param("status") OrderStatus status,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    @EntityGraph(attributePaths = {"user", "address", "items", "items.variant", "items.variant.product", "payment"})
    Optional<Order> findWithDetailsById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = :id")
    Optional<Order> findByIdForUpdate(@Param("id") Long id);
}
