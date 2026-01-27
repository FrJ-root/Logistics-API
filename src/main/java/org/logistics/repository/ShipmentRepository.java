package org.logistics.repository;

import org.logistics.entity.SalesOrder;
import org.logistics.entity.Shipment;
import org.logistics.enums.ShipmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ShipmentRepository extends JpaRepository<Shipment, Long> {
    Optional<Shipment> findBySalesOrder(SalesOrder order);
    Optional<Shipment> findBySalesOrderId(Long orderId);

    @Query("SELECT s FROM Shipment s WHERE s.salesOrder.client.id = :clientId")
    Page<Shipment> findByClientId(@Param("clientId") Long clientId, Pageable pageable);

    @Query("SELECT s FROM Shipment s WHERE s.salesOrder.client.id = :clientId AND s.status = :status")
    Page<Shipment> findByClientIdAndStatus(@Param("clientId") Long clientId,
                                           @Param("status") ShipmentStatus status,
                                           Pageable pageable);
}