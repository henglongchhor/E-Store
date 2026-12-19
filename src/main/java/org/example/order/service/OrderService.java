package org.example.order.service;

import org.example.order.dto.request.OrderCreateRequest;
import org.example.order.dto.request.OrderStatusUpdateRequest;
import org.example.order.dto.response.OrderResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface OrderService {
    OrderResponse checkout(String email, OrderCreateRequest request);

    Page<OrderResponse> getMine(String email, Pageable pageable);

    OrderResponse getMineById(String email, Long orderId);

    OrderResponse cancelMine(String email, Long orderId);

    Page<OrderResponse> getAll(Pageable pageable);

    OrderResponse updateStatus(Long orderId, String actorEmail, OrderStatusUpdateRequest request);
}
