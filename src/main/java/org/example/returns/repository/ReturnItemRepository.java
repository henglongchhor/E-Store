package org.example.returns.repository;

import org.example.returns.entity.ReturnItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReturnItemRepository extends JpaRepository<ReturnItem, Long> {
    List<ReturnItem> findByOrderItemId(Long orderItemId);

    @Query("select i from ReturnItem i where i.returnRequest.order.id = :orderId")
    List<ReturnItem> findByOrderId(@Param("orderId") Long orderId);
}
