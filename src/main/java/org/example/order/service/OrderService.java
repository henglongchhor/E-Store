package org.example.order.service;

import org.example.order.dto.request.OrderCreateRequest;
import org.example.order.dto.request.OrderStatusUpdateRequest;
import org.example.order.dto.response.OrderResponse;
import org.example.user.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface OrderService {
    OrderResponse checkout(User user, OrderCreateRequest request);

    Page<OrderResponse> getMine(User user, Pageable pageable);

    OrderResponse getMineById(User user, Long orderId);

    OrderResponse cancelMine(User user, Long orderId);

    Page<OrderResponse> getAll(Pageable pageable);

    OrderResponse updateStatus(Long orderId, User actor, OrderStatusUpdateRequest request);
}
