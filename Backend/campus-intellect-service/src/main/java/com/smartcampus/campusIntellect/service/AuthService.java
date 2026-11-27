package com.smartcampus.campusIntellect.service;

import com.smartcampus.campusIntellect.controller.AuthController;
import com.smartcampus.campusIntellect.dto.ForgotPasswordRequest;
import com.smartcampus.campusIntellect.dto.LoginRequest;
import com.smartcampus.campusIntellect.dto.RegisterRequest;
import com.smartcampus.campusIntellect.model.User;

public interface AuthService {
    AuthController.AuthResponse login(LoginRequest loginRequest);
    User register(RegisterRequest registerRequest);
    void forgotPassword(ForgotPasswordRequest request);
}
