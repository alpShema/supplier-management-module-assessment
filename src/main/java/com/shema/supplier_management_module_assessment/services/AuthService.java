package com.shema.supplier_management_module_assessment.services;

import com.shema.supplier_management_module_assessment.dtos.AuthDto;

public interface AuthService {
    AuthDto.AuthResponse register(AuthDto.RegisterRequest request);
    AuthDto.AuthResponse login(AuthDto.LoginRequest request);
}