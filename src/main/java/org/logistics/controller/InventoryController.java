package org.logistics.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.logistics.dto.InventoryMovementDTO;
import org.logistics.entity.InventoryMovement;
import org.logistics.service.InventoryService;
import lombok.RequiredArgsConstructor;
import java.util.Map;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;

    @PostMapping("/inbound")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public ResponseEntity<?> recordInbound(@RequestBody InventoryMovementDTO dto) {
        try {
            InventoryMovement movement = inventoryService.recordInbound(dto);
            return ResponseEntity.ok(movement);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/outbound")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public ResponseEntity<?> recordOutbound(@RequestBody InventoryMovementDTO dto) {
        try {
            InventoryMovement movement = inventoryService.recordOutbound(dto);
            return ResponseEntity.ok(movement);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/adjustment")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public ResponseEntity<?> recordAdjustment(@RequestBody InventoryMovementDTO dto) {
        try {
            InventoryMovement movement = inventoryService.recordAdjustment(dto);
            return ResponseEntity.ok(movement);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}