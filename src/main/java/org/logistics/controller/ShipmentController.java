package org.logistics.controller;

import lombok.RequiredArgsConstructor;
import org.logistics.dto.ShipmentDTO;
import org.logistics.entity.Client;
import org.logistics.entity.SalesOrder;
import org.logistics.entity.Shipment;
import org.logistics.entity.User;
import org.logistics.enums.ShipmentStatus;
import org.logistics.repository.ClientRepository;
import org.logistics.repository.ShipmentRepository;
import org.logistics.repository.UserRepository;
import org.logistics.service.ShipmentService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/shipments")
@RequiredArgsConstructor
public class ShipmentController {

    private final ShipmentService shipmentService;
    private final ShipmentRepository shipmentRepository;
    private final UserRepository userRepository;
    private final ClientRepository clientRepository;

    private Client getCurrentClient() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth.getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé"));

        return clientRepository.findByUserId(user.getId())
                .orElseThrow(() -> new RuntimeException("Profil client non trouvé"));
    }

    private boolean isWarehouseManager() {
        return SecurityContextHolder.getContext().getAuthentication()
                .getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_WAREHOUSE_MANAGER"));
    }

    // ============ CLIENT ENDPOINTS ============

    @GetMapping("/my-shipments")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<?> getMyShipments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status) {
        try {
            Client client = getCurrentClient();
            Pageable pageable = PageRequest.of(page, size, Sort.by("plannedDate").descending());
            Page<Shipment> shipments;

            if (status != null && !status.isEmpty()) {
                shipments = shipmentRepository.findByClientIdAndStatus(client.getId(),
                        ShipmentStatus.valueOf(status), pageable);
            } else {
                shipments = shipmentRepository.findByClientId(client.getId(), pageable);
            }

            return ResponseEntity.ok(shipments);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/order/{orderId}")
    @PreAuthorize("hasAnyRole('CLIENT', 'WAREHOUSE_MANAGER')")
    public ResponseEntity<?> getShipmentByOrder(@PathVariable Long orderId) {
        try {
            Shipment shipment = shipmentRepository.findBySalesOrderId(orderId)
                    .orElseThrow(() -> new RuntimeException("Aucune expédition trouvée pour cette commande"));

            // Check ownership for clients
            if (!isWarehouseManager()) {
                Client client = getCurrentClient();
                if (!shipment.getSalesOrder().getClient().getId().equals(client.getId())) {
                    return ResponseEntity.status(403).body(Map.of("error", "Accès refusé"));
                }
            }

            ShipmentDTO dto = ShipmentDTO.builder()
                    .id(shipment.getId())
                    .trackingNumber(shipment.getTrackingNumber())
                    .status(shipment.getStatus().name())
                    .plannedDate(shipment.getPlannedDate())
                    .shippedDate(shipment.getShippedDate())
                    .deliveredDate(shipment.getDeliveredDate())
                    .carrierId(shipment.getCarrier().getId())
                    .carrierName(shipment.getCarrier().getName())
                    .salesOrderId(shipment.getSalesOrder().getId())
                    .build();

            return ResponseEntity.ok(dto);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // ============ WAREHOUSE ENDPOINTS ============

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'WAREHOUSE_MANAGER')")
    public ResponseEntity<?> getAllShipments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("plannedDate").descending());
        return ResponseEntity.ok(shipmentRepository.findAll(pageable));
    }

    @PostMapping("/create")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public ResponseEntity<?> createShipment(@RequestParam Long orderId, @RequestParam Long carrierId) {
        try {
            Shipment shipment = shipmentService.createShipment(orderId, carrierId);
            return ResponseEntity.ok(shipment);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{id}/update-status")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public ResponseEntity<?> updateShipmentStatus(@PathVariable Long id, @RequestParam ShipmentStatus status) {
        try {
            Shipment updated = shipmentService.updateStatus(id, status);
            return ResponseEntity.ok(updated);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}