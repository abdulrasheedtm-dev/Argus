package com.argus.riskengine.users.controller;

import com.argus.riskengine.users.dto.*;
import com.argus.riskengine.users.service.AuthenticationService;
import com.argus.riskengine.users.service.RefreshTokenService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth/v1")
public class AuthenticationController {
    private final AuthenticationService authenticationService;
    private final RefreshTokenService refreshTokenService;

    public AuthenticationController(AuthenticationService authenticationService, RefreshTokenService refreshTokenService) {
        this.authenticationService = authenticationService;
        this.refreshTokenService = refreshTokenService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponseDto> login(@Valid @RequestBody LoginRequestDto request) {
        LoginResponseDto response = authenticationService.authenticate(request.email(), request.password());
        return ResponseEntity.ok()
                             .body(response);
    }

    @PostMapping("/refresh")
    public ResponseEntity<RefreshResponseDto> refresh(@Valid @RequestBody RefreshRequestDto request) {
        RefreshResponseDto response = refreshTokenService.refreshAccessToken(request.refreshToken());
        return ResponseEntity.ok()
                             .body(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody LogoutRequestDto request) {
        refreshTokenService.logout(request.refreshToken());
        return ResponseEntity.status(HttpStatus.NO_CONTENT)
                             .build();
    }
}
