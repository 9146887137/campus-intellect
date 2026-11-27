package com.smartcampus.campusIntellect.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import com.smartcampus.campusIntellect.service.SmsService;

/**
 * No-op SMS when attendance.sms.enabled=false.
 * OTP is only logged (check backend logs for testing).
 */
@Service
@ConditionalOnProperty(name = "attendance.sms.enabled", havingValue = "false", matchIfMissing = true)
public class NoOpSmsServiceImpl implements SmsService {

    private static final Logger log = LoggerFactory.getLogger(NoOpSmsServiceImpl.class);

    @Override
    public boolean sendOtp(String mobile, String otp) {
        log.info("SMS disabled. OTP for {}: {} (check logs for testing)", mobile, otp);
        return false;
    }
}
