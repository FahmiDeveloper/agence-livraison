package com.colisflow.controller;

import com.colisflow.dto.AuthDtos.UserSummary;
import com.colisflow.dto.UserDtos.*;
import com.colisflow.entity.User;
import com.colisflow.entity.enums.Role;
import com.colisflow.entity.enums.UserStatus;
import com.colisflow.service.AuthService;
import com.colisflow.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final AuthService authService;

    @GetMapping("/users")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public List<UserSummary> listUsers(@RequestParam(required = false) Role role) {
        return userService.listUsers(role);
    }

    @GetMapping("/users/couriers")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public List<UserSummary> listCouriers() {
        return userService.listActiveCouriers();
    }

    @GetMapping("/users/clients")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public List<UserSummary> listClients() {
        return userService.listClients();
    }

    @PostMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserSummary> createUser(@Valid @RequestBody CreateUserRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(userService.createUser(req, authService.getCurrentUser()));
    }

    @PutMapping("/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public UserSummary updateUser(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest req) {
        return userService.updateUser(id, req, authService.getCurrentUser());
    }

    @PatchMapping("/users/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public UserSummary updateUserStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        UserStatus status = UserStatus.valueOf(body.get("status"));
        return userService.updateStatus(id, status, authService.getCurrentUser());
    }

    // --- Client Pickup Addresses ---
    @GetMapping("/pickup-addresses")
    @PreAuthorize("hasAnyRole('CLIENT', 'ADMIN', 'AGENT')")
    public List<PickupAddressResponse> myAddresses(@RequestParam(required = false) Long clientId) {
        User current = authService.getCurrentUser();
        Long targetId = (current.getRole() == Role.CLIENT || clientId == null) ? current.getId() : clientId;
        return userService.listAddresses(targetId);
    }

    @PostMapping("/pickup-addresses")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<PickupAddressResponse> addAddress(@Valid @RequestBody PickupAddressRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(userService.addAddress(authService.getCurrentUser(), req));
    }

    @DeleteMapping("/pickup-addresses/{id}")
    @PreAuthorize("hasRole('CLIENT')")
    public Map<String, String> deleteAddress(@PathVariable Long id) {
        userService.deleteAddress(authService.getCurrentUser(), id);
        return Map.of("message", "Adresse supprimée");
    }
}
