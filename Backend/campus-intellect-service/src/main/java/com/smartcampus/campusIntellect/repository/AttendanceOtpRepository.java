package com.smartcampus.campusIntellect.repository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.smartcampus.campusIntellect.model.AttendanceOtp;

public interface AttendanceOtpRepository extends JpaRepository<AttendanceOtp, Long> {

    @Query("SELECT o FROM AttendanceOtp o WHERE o.student.id = :studentId AND o.otp = :otp AND o.expiryTime > :now AND o.used = false")
    Optional<AttendanceOtp> findValidOtp(@Param("studentId") Long studentId, @Param("otp") String otp, @Param("now") LocalDateTime now);
}
