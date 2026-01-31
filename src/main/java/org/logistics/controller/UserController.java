package org.logistics.controller;

import org.logistics.dto.UserDTO;
import org.logistics.service.UserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {

        private final UserService userService;

        public UserController(UserService userService) {
                this.userService = userService;
        }

        @GetMapping
        public ResponseEntity<Page<UserDTO>> getAllUsers(
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "10") int size) {
                Pageable pageable = PageRequest.of(page, size);
                Page<UserDTO> users = userService.findAll(pageable)
                                .map(user -> UserDTO.builder()
                                                .id(user.getId())
                                                .email(user.getEmail())
                                                .role(user.getRole())
                                                .active(user.isActive())
                                                .build());
                return ResponseEntity.ok(users);
        }

        @PatchMapping("/{id}/toggle-active")
        public ResponseEntity<UserDTO> toggleActive(@PathVariable Long id) {
                return userService.toggleActive(id)
                                .map(user -> UserDTO.builder()
                                                .id(user.getId())
                                                .email(user.getEmail())
                                                .role(user.getRole())
                                                .active(user.isActive())
                                                .build())
                                .map(ResponseEntity::ok)
                                .orElseGet(() -> ResponseEntity.notFound().build());
        }

        @PutMapping("/{id}")
        public ResponseEntity<UserDTO> updateUser(@PathVariable Long id, @RequestBody UserDTO dto) {
                return userService.updateUser(id, dto)
                                .map(user -> UserDTO.builder()
                                                .id(user.getId())
                                                .email(user.getEmail())
                                                .role(user.getRole())
                                                .active(user.isActive())
                                                .passwordHash(null)
                                                .build())
                                .map(ResponseEntity::ok)
                                .orElseGet(() -> ResponseEntity.notFound().build());
        }

}