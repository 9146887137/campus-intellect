package com.smartcampus.campusIntellect.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.smartcampus.campusIntellect.dto.ForgotPasswordRequest;
import com.smartcampus.campusIntellect.dto.LoginRequest;
import com.smartcampus.campusIntellect.dto.RegisterRequest;
import com.smartcampus.campusIntellect.dto.ResponseDto;
import com.smartcampus.campusIntellect.model.User;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/auth")
public interface AuthController {

    @PostMapping("/login")
    ResponseEntity<ResponseDto<AuthResponse>> login(@Valid @RequestBody LoginRequest loginRequest);

    @PostMapping("/register")
    ResponseEntity<ResponseDto<User>> register(@Valid @RequestBody RegisterRequest registerRequest);

    @PostMapping("/forgot-password")
    ResponseEntity<ResponseDto<Void>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request);

    class AuthResponse {
        private String token;
        private String type = "Bearer";
        private String username;
        private Long userId;
        private Boolean needsUpdate;
        private Long institutionId;
        private String institutionName;
        private Long departmentId;
        private String departmentName;
        private String firstName;
        private String lastName;
        private String[] roles;
        private Long studentId;

        public AuthResponse(String token, String username) {
            this.token = token;
            this.username = username;
        }

        public AuthResponse(String token, String username, Long userId, Boolean needsUpdate) {
            this.token = token;
            this.username = username;
            this.userId = userId;
            this.needsUpdate = needsUpdate;
        }

        public AuthResponse(String token, String username, Long userId, Boolean needsUpdate, 
                           Long institutionId, String institutionName, Long departmentId, String departmentName,
                           String firstName, String lastName, String[] roles, Long studentId) {
            this.token = token;
            this.username = username;
            this.userId = userId;
            this.needsUpdate = needsUpdate;
            this.institutionId = institutionId;
            this.institutionName = institutionName;
            this.departmentId = departmentId;
            this.departmentName = departmentName;
            this.firstName = firstName;
            this.lastName = lastName;
            this.roles = roles;
            this.studentId = studentId;
        }

        public String getToken() {
            return token;
        }

        public void setToken(String token) {
            this.token = token;
        }

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public Long getUserId() {
            return userId;
        }

        public void setUserId(Long userId) {
            this.userId = userId;
        }

        public Boolean getNeedsUpdate() {
            return needsUpdate;
        }

        public void setNeedsUpdate(Boolean needsUpdate) {
            this.needsUpdate = needsUpdate;
        }

        public Long getInstitutionId() {
            return institutionId;
        }

        public void setInstitutionId(Long institutionId) {
            this.institutionId = institutionId;
        }

        public String getInstitutionName() {
            return institutionName;
        }

        public void setInstitutionName(String institutionName) {
            this.institutionName = institutionName;
        }

        public Long getDepartmentId() {
            return departmentId;
        }

        public void setDepartmentId(Long departmentId) {
            this.departmentId = departmentId;
        }

        public String getDepartmentName() {
            return departmentName;
        }

        public void setDepartmentName(String departmentName) {
            this.departmentName = departmentName;
        }

        public String getFirstName() { return firstName; }
        public void setFirstName(String firstName) { this.firstName = firstName; }
        public String getLastName() { return lastName; }
        public void setLastName(String lastName) { this.lastName = lastName; }
        public String[] getRoles() { return roles; }
        public void setRoles(String[] roles) { this.roles = roles; }
        public Long getStudentId() { return studentId; }
        public void setStudentId(Long studentId) { this.studentId = studentId; }
    }
}

