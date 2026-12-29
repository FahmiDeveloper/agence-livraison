package com.colisflow.controller;

import com.colisflow.dto.ParcelDtos.*;
import com.colisflow.entity.enums.ParcelStatus;
import com.colisflow.service.AuthService;
import com.colisflow.service.BulkImportService;
import com.colisflow.service.ParcelService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/parcels")
@RequiredArgsConstructor
public class ParcelController {

    private final ParcelService parcelService;
    private final BulkImportService bulkImportService;
    private final AuthService authService;

    @GetMapping
    public List<ParcelResponse> listParcels(
            @RequestParam(required = false) ParcelStatus status,
            @RequestParam(required = false) Long zoneId,
            @RequestParam(required = false) Long courierId,
            @RequestParam(required = false) Long clientId,
            @RequestParam(required = false) String q) {
        return parcelService.searchParcels(authService.getCurrentUser(), status, zoneId, courierId, clientId, q);
    }

    @GetMapping("/{id}")
    public ParcelResponse getById(@PathVariable Long id) {
        return parcelService.getParcelById(id, authService.getCurrentUser());
    }

    @GetMapping("/code/{trackingCode}")
    public ParcelResponse getByCode(@PathVariable String trackingCode) {
        return parcelService.getParcelByCode(trackingCode, authService.getCurrentUser());
    }

    @PostMapping("/batch")
    public List<ParcelResponse> getBatch(@RequestBody List<Long> ids) {
        return parcelService.getBatchParcels(ids, authService.getCurrentUser());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('CLIENT', 'ADMIN', 'AGENT')")
    public ResponseEntity<ParcelResponse> createParcel(@Valid @RequestBody CreateParcelRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(parcelService.createParcel(req, authService.getCurrentUser(), null));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('CLIENT', 'ADMIN', 'AGENT')")
    public ParcelResponse updateParcel(@PathVariable Long id, @Valid @RequestBody UpdateParcelRequest req) {
        return parcelService.updateParcel(id, req, authService.getCurrentUser());
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT', 'LIVREUR')")
    public ParcelResponse updateStatus(@PathVariable Long id, @Valid @RequestBody UpdateStatusRequest req) {
        return parcelService.updateStatus(id, req, authService.getCurrentUser());
    }

    @PostMapping("/assign")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public List<ParcelResponse> assignToCourier(@Valid @RequestBody AssignCourierRequest req) {
        return parcelService.assignToCourier(req, authService.getCurrentUser());
    }

    @PostMapping("/scan")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT', 'LIVREUR')")
    public ScanResponse scanParcel(@Valid @RequestBody ScanRequest req) {
        return parcelService.handleScan(req, authService.getCurrentUser());
    }

    @PostMapping("/import")
    @PreAuthorize("hasAnyRole('CLIENT', 'ADMIN', 'AGENT')")
    public BulkImportResult importBulk(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) Long clientId) {
        return bulkImportService.importFile(file, authService.getCurrentUser(), clientId);
    }

    @GetMapping("/import/template/excel")
    public ResponseEntity<byte[]> downloadExcelTemplate() {
        byte[] bytes = bulkImportService.generateExcelTemplate();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"modele_colis_colisflow.xlsx\"")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(bytes);
    }

    @GetMapping("/import/template/csv")
    public ResponseEntity<byte[]> downloadCsvTemplate() {
        byte[] bytes = bulkImportService.generateCsvTemplate();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"modele_colis_colisflow.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(bytes);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('CLIENT', 'ADMIN')")
    public Map<String, String> deleteParcel(@PathVariable Long id) {
        parcelService.deleteParcel(id, authService.getCurrentUser());
        return Map.of("message", "Colis supprimé");
    }
}
