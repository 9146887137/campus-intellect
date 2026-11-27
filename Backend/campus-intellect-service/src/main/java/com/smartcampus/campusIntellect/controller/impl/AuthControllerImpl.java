package com.smartcampus.campusIntellect.controller.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.smartcampus.campusIntellect.controller.AuthController;
import com.smartcampus.campusIntellect.dto.ForgotPasswordRequest;
import com.smartcampus.campusIntellect.dto.LoginRequest;
import com.smartcampus.campusIntellect.dto.RegisterRequest;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.exception.generic.BusinessException;
import com.smartcampus.campusIntellect.model.User;
import com.smartcampus.campusIntellect.service.AuthService;

import jakarta.validation.Valid;

@RestController("authController")
public class AuthControllerImpl implements AuthController {

    @Autowired
    private AuthService authService;

    @Override
    public ResponseEntity<ResponseDto<AuthController.AuthResponse>> login(@Valid @RequestBody LoginRequest loginRequest) {
        try {
            AuthController.AuthResponse authResponse = authService.login(loginRequest);
            ResponseDto<AuthController.AuthResponse> responseDto = new ResponseDto<>(
                    authResponse, HttpStatus.OK.value(), "Login successful");
            return ResponseEntity.ok(responseDto);
        } catch (Exception e) {
            ResponseDto<AuthController.AuthResponse> errorResponse = new ResponseDto<>(
                    null, HttpStatus.UNAUTHORIZED.value(), "Authentication failed: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errorResponse);
        }
    }

    @Override
    public ResponseEntity<ResponseDto<User>> register(@Valid @RequestBody RegisterRequest registerRequest) {
        try {
            User registeredUser = authService.register(registerRequest);
            
            ResponseDto<User> responseDto = new ResponseDto<>(
                    registeredUser, HttpStatus.OK.value(), "User registered successfully");
            return ResponseEntity.ok(responseDto);
        } catch (BusinessException e) {
            ResponseDto<User> errorResponse = new ResponseDto<>(
                    null, HttpStatus.BAD_REQUEST.value(), "Registration failed: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        } catch (Exception e) {
            ResponseDto<User> errorResponse = new ResponseDto<>(
                    null, HttpStatus.BAD_REQUEST.value(), "Registration failed: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        }
    }

    @Override
    public ResponseEntity<ResponseDto<Void>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request);
        ResponseDto<Void> responseDto = new ResponseDto<>(null, HttpStatus.OK.value(),
            "If this email is registered, you will receive a password reset email.");
        return ResponseEntity.ok(responseDto);
    }
}

