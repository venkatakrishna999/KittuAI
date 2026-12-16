package com.kittuai.kittuai_backend.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.kittuai.kittuai_backend.dto.auth.AuthResponse;
import com.kittuai.kittuai_backend.dto.auth.LoginRequest;
import com.kittuai.kittuai_backend.dto.auth.RegisterRequest;
import com.kittuai.kittuai_backend.service.AuthenticationService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthenticationController {

    private final AuthenticationService authenticationService;

    public AuthenticationController(
            AuthenticationService authenticationService) {
        this.authenticationService = authenticationService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request) {

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(authenticationService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request) {

        return ResponseEntity.ok(
            authenticationService.login(request)
        );
    }
}