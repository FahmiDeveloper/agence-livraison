package com.colisflow.controller;

import com.colisflow.dto.UserDtos.*;
import com.colisflow.service.AuthService;
import com.colisflow.service.PricingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/pricing")
@RequiredArgsConstructor
public class PricingController {

    private final PricingService pricingService;
    private final AuthService authService;

    @GetMapping("/zones")
    public List<ZoneResponse> listZones(@RequestParam(defaultValue = "false") boolean onlyActive) {
        return pricingService.listZones(onlyActive);
    }

    @PostMapping("/zones")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ZoneResponse> createZone(@Valid @RequestBody ZoneRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(pricingService.createZone(req, authService.getCurrentUser()));
    }

    @PutMapping("/zones/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ZoneResponse updateZone(@PathVariable Long id, @Valid @RequestBody ZoneRequest req) {
        return pricingService.updateZone(id, req, authService.getCurrentUser());
    }

    @GetMapping("/custom")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public List<CustomPricingResponse> listAllCustom() {
        return pricingService.listAllCustomPricing();
    }

    @GetMapping("/custom/client/{clientId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT', 'CLIENT')")
    public List<CustomPricingResponse> listClientCustom(@PathVariable Long clientId) {
        return pricingService.listCustomPricingForClient(clientId);
    }

    @PostMapping("/custom")
    @PreAuthorize("hasRole('ADMIN')")
    public CustomPricingResponse upsertCustom(@Valid @RequestBody CustomPricingRequest req) {
        return pricingService.upsertCustomPricing(req, authService.getCurrentUser());
    }

    @DeleteMapping("/custom/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, String> deleteCustom(@PathVariable Long id) {
        pricingService.deleteCustomPricing(id, authService.getCurrentUser());
        return Map.of("message", "Tarif personnalisé supprimé");
    }
}
