package com.smartcampus.campusIntellect.service;

/**
 * SMS service for sending OTP to mobile numbers.
 * Implementations: MSG91 (India), Twilio, etc.
 */
public interface SmsService {

    /**
     * Send OTP to the given mobile number.
     * @param mobile Phone number (10 digits for India, or with country code)
     * @param otp 6-digit OTP
     * @return true if sent successfully
     */
    boolean sendOtp(String mobile, String otp);
}
