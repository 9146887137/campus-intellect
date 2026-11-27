package com.smartcampus.campusIntellect.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.smartcampus.campusIntellect.service.AttendanceQrService;

@Configuration
public class AttendanceConfig {

    @Value("${attendance.qr.secret:}")
    private String qrSecret;

    @Bean
    public AttendanceQrService attendanceQrService() {
        return new AttendanceQrService(qrSecret);
    }
}
