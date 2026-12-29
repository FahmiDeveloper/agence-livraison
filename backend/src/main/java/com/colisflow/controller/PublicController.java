package com.colisflow.controller;

import com.colisflow.dto.ParcelDtos.PublicTrackingResponse;
import com.colisflow.dto.UserDtos.ZoneResponse;
import com.colisflow.service.ParcelService;
import com.colisflow.service.PricingService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicController {

    private final ParcelService parcelService;
    private final PricingService pricingService;

    @Value("${app.name:ColisFlow Express}")
    private String appName;

    @Value("${app.legal-address:Centre Urbain Nord, Tunis}")
    private String legalAddress;

    @Value("${app.legal-phone:+216 71 000 000}")
    private String legalPhone;

    @Value("${app.legal-email:contact@colisflow.tn}")
    private String legalEmail;

    @Value("${app.currency:DT}")
    private String currency;

    @GetMapping("/tracking/{code}")
    public PublicTrackingResponse trackParcel(@PathVariable String code) {
        return parcelService.getPublicTracking(code);
    }

    @GetMapping("/zones")
    public List<ZoneResponse> listPublicZones() {
        return pricingService.listZones(true);
    }

    @GetMapping("/info")
    public Map<String, Object> agencyInfo() {
        return Map.of(
                "name", appName,
                "address", legalAddress,
                "phone", legalPhone,
                "email", legalEmail,
                "currency", currency
        );
    }
}
