package com.colisflow.controller;

import com.colisflow.dto.AuthDtos.*;
import com.colisflow.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@Valid @RequestBody RegisterRequest req) {
        UserSummary created = authService.registerClient(req);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "message", "Inscription enregistrée ! Votre compte sera activé après validation par l'agence.",
                "user", created
        ));
    }

    @GetMapping("/me")
    public UserSummary me() {
        return authService.toSummary(authService.getCurrentUser());
    }

    @PutMapping("/profile")
    public UserSummary updateProfile(@Valid @RequestBody UpdateProfileRequest req) {
        return authService.updateProfile(req);
    }

    @PostMapping("/change-password")
    public Map<String, String> changePassword(@Valid @RequestBody ChangePasswordRequest req) {
        authService.changePassword(req);
        return Map.of("message", "Mot de passe modifié avec succès");
    }
}
