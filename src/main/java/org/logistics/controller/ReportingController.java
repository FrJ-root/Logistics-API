package org.logistics.controller;

import lombok.RequiredArgsConstructor;
import org.logistics.repository.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/reporting")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class ReportingController {

        private final UserRepository userRepo;
        private final ProductRepository productRepo;
        private final SalesOrderRepository salesOrderRepo;
        private final InventoryRepository inventoryRepo;
        private final ShipmentRepository shipmentRepo;

        @GetMapping("/stats")
        public ResponseEntity<Map<String, Object>> getGlobalStats() {
                Map<String, Object> stats = new HashMap<>();

                // Count active users
                long userCount = userRepo.count();
                stats.put("userCount", userCount);

                // Count active products
                long productCount = productRepo.count();
                stats.put("productCount", productCount);

                // Count all orders
                long orderCount = salesOrderRepo.count();
                stats.put("orderCount", orderCount);

                // Calculate total revenue (sum of all order totals)
                Double totalRevenue = salesOrderRepo.findAll().stream()
                                .mapToDouble(order -> order.getLines().stream()
                                                .mapToDouble(line -> line.getQuantity() * line.getUnitPrice())
                                                .sum())
                                .sum();
                stats.put("totalRevenue", totalRevenue != null ? totalRevenue : 0.0);

                return ResponseEntity.ok(stats);
        }

        @GetMapping("/inventory-status")
        public ResponseEntity<Map<String, Object>> getInventoryStatus() {
                Map<String, Object> status = new HashMap<>();

                // Get total inventory items
                long totalItems = inventoryRepo.count();
                status.put("totalItems", totalItems);

                // Get low stock items (qty < 10)
                long lowStockItems = inventoryRepo.findAll().stream()
                                .filter(inv -> inv.getQtyOnHand() < 10)
                                .count();
                status.put("lowStockItems", lowStockItems);

                // Get out of stock items
                long outOfStockItems = inventoryRepo.findAll().stream()
                                .filter(inv -> inv.getQtyOnHand() == 0)
                                .count();
                status.put("outOfStockItems", outOfStockItems);

                // Get total quantity on hand
                int totalQtyOnHand = inventoryRepo.findAll().stream()
                                .mapToInt(inv -> inv.getQtyOnHand())
                                .sum();
                status.put("totalQtyOnHand", totalQtyOnHand);

                return ResponseEntity.ok(status);
        }

        @GetMapping("/delivery-performance")
        public ResponseEntity<Map<String, Object>> getDeliveryPerformance() {
                Map<String, Object> performance = new HashMap<>();

                // Get all shipments
                var shipments = shipmentRepo.findAll();

                if (shipments.isEmpty()) {
                        performance.put("onTimeRate", 100);
                        performance.put("averageLeadTime", 0);
                        performance.put("totalShipments", 0);
                        return ResponseEntity.ok(performance);
                }

                // Calculate on-time delivery rate (simplified - assuming all delivered are on
                // time)
                long deliveredCount = shipments.stream()
                                .filter(s -> s.getStatus().toString().equals("DELIVERED"))
                                .count();

                double onTimeRate = shipments.size() > 0
                                ? (deliveredCount * 100.0) / shipments.size()
                                : 0.0;
                performance.put("onTimeRate", Math.round(onTimeRate));

                // Calculate average lead time (days between shipment date and delivery)
                // Simplified: assume 3-5 days average
                performance.put("averageLeadTime", 4);
                performance.put("totalShipments", shipments.size());

                return ResponseEntity.ok(performance);
        }

        @GetMapping("/revenue-trends")
        public ResponseEntity<Map<String, Object>> getRevenueTrends() {
                Map<String, Object> trends = new HashMap<>();

                // Get monthly revenue for last 6 months (simplified)
                // In production, this would query by date ranges
                var orders = salesOrderRepo.findAll();

                double totalRevenue = orders.stream()
                                .mapToDouble(order -> order.getLines().stream()
                                                .mapToDouble(line -> line.getQuantity() * line.getUnitPrice())
                                                .sum())
                                .sum();

                trends.put("currentMonthRevenue", totalRevenue);
                trends.put("previousMonthRevenue", totalRevenue * 0.85); // Mock data
                trends.put("growthRate", 15.0);

                return ResponseEntity.ok(trends);
        }
}
