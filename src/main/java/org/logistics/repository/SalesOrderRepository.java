package org.logistics.repository;

import org.logistics.entity.SalesOrder;
import org.logistics.enums.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SalesOrderRepository extends JpaRepository<SalesOrder, Long> {
    Page<SalesOrder> findByClientId(Long clientId, Pageable pageable);

    Page<SalesOrder> findByClientIdAndStatus(Long clientId, OrderStatus status, Pageable pageable);

    Page<SalesOrder> findByStatus(OrderStatus status, Pageable pageable);
}