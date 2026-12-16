package com.kittuai.kittuai_backend.service;

import com.kittuai.kittuai_backend.dto.auth.AuthResponse;
import com.kittuai.kittuai_backend.dto.auth.LoginRequest;
import com.kittuai.kittuai_backend.dto.auth.RegisterRequest;

public interface AuthenticationService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);
}