package org.logistics.controller;

import lombok.RequiredArgsConstructor;
import org.logistics.dto.SalesOrderDTO;
import org.logistics.entity.Client;
import org.logistics.entity.SalesOrder;
import org.logistics.entity.User;
import org.logistics.repository.ClientRepository;
import org.logistics.repository.SalesOrderRepository;
import org.logistics.repository.UserRepository;
import org.logistics.service.SalesOrderService;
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
@RequestMapping("/api/sales-orders")
@RequiredArgsConstructor
public class SalesOrderController {

    private final SalesOrderService salesOrderService;
    private final SalesOrderRepository salesOrderRepository;
    private final UserRepository userRepository;
    private final ClientRepository clientRepository;

    private Client getCurrentClient() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth.getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé"));

        return clientRepository.findByUserId(user.getId())
                .orElseThrow(() -> new RuntimeException("Profil client non trouvé pour cet utilisateur"));
    }

    private boolean isAdmin() {
        return SecurityContextHolder.getContext().getAuthentication()
                .getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    private boolean isWarehouseManager() {
        return SecurityContextHolder.getContext().getAuthentication()
                .getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_WAREHOUSE_MANAGER"));
    }

    // ============ CLIENT ENDPOINTS ============

    @GetMapping("/my-orders")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<?> getMyOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String status) {
        try {
            Client client = getCurrentClient();
            Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
            Page<SalesOrder> orders;

            if (status != null && !status.isEmpty()) {
                orders = salesOrderRepository.findByClientIdAndStatus(client.getId(),
                        org.logistics.enums.OrderStatus.valueOf(status), pageable);
            } else {
                orders = salesOrderRepository.findByClientId(client.getId(), pageable);
            }

            return ResponseEntity.ok(orders);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CLIENT', 'ADMIN', 'WAREHOUSE_MANAGER')")
    public ResponseEntity<?> getOrderById(@PathVariable Long id) {
        try {
            SalesOrder order = salesOrderRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Commande non trouvée"));

            // Check ownership for clients
            if (!isAdmin() && !isWarehouseManager()) {
                Client client = getCurrentClient();
                if (!order.getClient().getId().equals(client.getId())) {
                    return ResponseEntity.status(403).body(Map.of("error", "Accès refusé"));
                }
            }

            return ResponseEntity.ok(order);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<?> createOrder(@RequestBody SalesOrderDTO dto) {
        try {
            Client client = getCurrentClient();
            SalesOrder order = salesOrderService.createOrder(dto, client.getId());
            return ResponseEntity.ok(order);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('CLIENT', 'ADMIN')")
    public ResponseEntity<?> cancelOrder(@PathVariable Long id) {
        try {
            SalesOrder canceledOrder = salesOrderService.cancelOrder(id, isAdmin());
            return ResponseEntity.ok(canceledOrder);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{id}/reserve")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<?> reserveOrder(@PathVariable Long id,
                                          @RequestParam(defaultValue = "false") boolean allowPartial) {
        try {
            // Verify ownership
            Client client = getCurrentClient();
            SalesOrder order = salesOrderRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Commande non trouvée"));

            if (!order.getClient().getId().equals(client.getId())) {
                return ResponseEntity.status(403).body(Map.of("error", "Accès refusé"));
            }

            SalesOrder reserved = salesOrderService.reserveOrder(id, allowPartial);
            return ResponseEntity.ok(reserved);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // ============ WAREHOUSE ENDPOINTS ============

    @PostMapping("/{id}/warehouse-reserve")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public ResponseEntity<?> reserveOrderWarehouse(@PathVariable Long id,
                                                   @RequestParam(defaultValue = "false") boolean allowPartial) {
        try {
            SalesOrder order = salesOrderService.reserveOrderWarehouse(id, allowPartial);
            return ResponseEntity.ok(order);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{orderId}/ship")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public ResponseEntity<?> shipOrder(@PathVariable Long orderId,
                                       @RequestParam Long shipmentId) {
        try {
            SalesOrder order = salesOrderService.shipOrder(orderId, shipmentId);
            return ResponseEntity.ok(order);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{orderId}/deliver")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public ResponseEntity<?> deliverOrder(@PathVariable Long orderId,
                                          @RequestParam Long shipmentId) {
        try {
            SalesOrder order = salesOrderService.deliverOrder(orderId, shipmentId);
            return ResponseEntity.ok(order);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // ============ ADMIN ENDPOINTS ============

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'WAREHOUSE_MANAGER')")
    public ResponseEntity<?> getAllOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(salesOrderRepository.findAll(pageable));
    }

    @GetMapping("/status/{status}")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAREHOUSE_MANAGER')")
    public ResponseEntity<?> getOrdersByStatus(
            @PathVariable String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(salesOrderRepository.findByStatus(
                org.logistics.enums.OrderStatus.valueOf(status), pageable));
    }
}