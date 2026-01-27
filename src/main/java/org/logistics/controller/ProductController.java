package org.logistics.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.logistics.service.ProductService;
import org.logistics.mapper.ProductMapper;
import org.logistics.dto.ProductDTO;
import java.util.Map;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService service;
    private final ProductMapper mapper;

    public ProductController(ProductService service, ProductMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @GetMapping("/sku/{sku}")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<?> getBySku(@PathVariable String sku) {
        return service.findBySku(sku)
                .map(dto -> {
                    if (!dto.isActive()) {
                        return ResponseEntity.ok(Map.of(
                                "sku", dto.getSku(),
                                "name", dto.getName(),
                                "category", dto.getCategory(),
                                "active", false,
                                "availability", "Indisponible à la vente"
                        ));
                    }
                    return ResponseEntity.ok(Map.of(
                            "sku", dto.getSku(),
                            "name", dto.getName(),
                            "category", dto.getCategory(),
                            "active", true,
                            "availability", "Disponible"
                    ));
                })
                .orElseGet(() -> ResponseEntity.status(404).body(Map.of("error", "Produit non trouvé")));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> create(@RequestBody ProductDTO dto) {
        return ResponseEntity.ok(mapper.toDTO(service.create(dto)));
    }

    @GetMapping
    public ResponseEntity<?> list() {
        return ResponseEntity.ok(
                service.findAll().stream().map(mapper::toDTO).toList()
        );
    }

    @GetMapping("/active")
    public ResponseEntity<?> listActive(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size) {
        var activeProducts = service.findAll().stream()
                .filter(p -> p.isActive())
                .map(mapper::toDTO)
                .toList();

        // Simple pagination
        int start = Math.min(page * size, activeProducts.size());
        int end = Math.min(start + size, activeProducts.size());
        var pagedContent = activeProducts.subList(start, end);

        return ResponseEntity.ok(Map.of(
                "content", pagedContent,
                "totalElements", activeProducts.size(),
                "totalPages", (int) Math.ceil((double) activeProducts.size() / size),
                "number", page,
                "size", size
        ));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> update(@PathVariable Long id, @RequestBody ProductDTO dto) {
        return service.update(id, dto)
                .map(mapper::toDTO)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(404).body(null));
    }

    @PutMapping("/{id}/deactivate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> deactivate(@PathVariable Long id) {
        try {
            var result = service.deactivate(id);
            if (result.isEmpty()) {
                return ResponseEntity.status(404).body(Map.of("error", "Product not found"));
            }
            return ResponseEntity.ok(Map.of(
                    "message", "Product deactivated successfully",
                    "product", result.get()
            ));
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{id}/activate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> activate(@PathVariable Long id) {
        try {
            var result = service.activate(id);
            if (result.isEmpty()) {
                return ResponseEntity.status(404).body(Map.of("error", "Product not found"));
            }
            return ResponseEntity.ok(result.get());
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

}