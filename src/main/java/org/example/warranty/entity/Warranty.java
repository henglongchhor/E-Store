package org.example.warranty.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.example.order.entity.Order;
import org.example.order.entity.OrderItem;
import org.example.user.entity.User;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "warranties",
        uniqueConstraints = {@UniqueConstraint(columnNames = {"order_item_id", "unit_number"}),
                @UniqueConstraint(columnNames = "serial_number")})
@Getter @Setter @NoArgsConstructor
public class Warranty {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_item_id", nullable = false)
    private OrderItem orderItem;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "unit_number", nullable = false)
    private int unitNumber;

    @Column(name = "serial_number", unique = true, length = 150)
    private String serialNumber;

    @Column(name = "warranty_months", nullable = false)
    private int warrantyMonths;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private WarrantyStatus status = WarrantyStatus.PENDING;

    @Column(name = "starts_at")
    private LocalDate startsAt;

    @Column(name = "expires_at")
    private LocalDate expiresAt;

    @Column(name = "claim_note", length = 500)
    private String claimNote;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
