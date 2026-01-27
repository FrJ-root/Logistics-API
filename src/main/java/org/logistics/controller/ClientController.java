package org.logistics.controller;

import lombok.RequiredArgsConstructor;
import org.logistics.entity.Client;
import org.logistics.entity.SalesOrder;
import org.logistics.entity.Shipment;
import org.logistics.entity.User;
import org.logistics.repository.ClientRepository;
import org.logistics.repository.SalesOrderRepository;
import org.logistics.repository.ShipmentRepository;
import org.logistics.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/client")
@RequiredArgsConstructor
public class ClientController {

    private final UserRepository userRepository;
    private final ClientRepository clientRepository;
    private final SalesOrderRepository salesOrderRepository;
    private final ShipmentRepository shipmentRepository;

    private Client getCurrentClient() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth.getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Utilisateur non trouvé"));

        return clientRepository.findByUserId(user.getId())
                .orElseThrow(() -> new RuntimeException("Profil client non trouvé"));
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<?> clientDashboard() {
        try {
            Client client = getCurrentClient();
            return ResponseEntity.ok(Map.of(
                    "message", "Welcome CLIENT!",
                    "clientId", client.getId(),
                    "clientName", client.getName()
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/profile")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<?> getProfile() {
        try {
            Client client = getCurrentClient();
            return ResponseEntity.ok(Map.of(
                    "id", client.getId(),
                    "name", client.getName(),
                    "contactInfo", client.getContactInfo() != null ? client.getContactInfo() : "",
                    "email", client.getUser().getEmail()
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}