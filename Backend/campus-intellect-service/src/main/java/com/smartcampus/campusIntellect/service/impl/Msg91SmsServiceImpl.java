package com.smartcampus.campusIntellect.service.impl;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.smartcampus.campusIntellect.service.SmsService;

/**
 * MSG91 SMS gateway for sending OTP (India).
 * Sign up at https://msg91.com and get your auth key.
 */
@Service
@ConditionalOnProperty(name = "attendance.sms.enabled", havingValue = "true")
public class Msg91SmsServiceImpl implements SmsService {

    private static final Logger log = LoggerFactory.getLogger(Msg91SmsServiceImpl.class);
    private static final String MSG91_URL = "https://api.msg91.com/api/sendotp.php";
    private static final Pattern INDIAN_10_DIGIT = Pattern.compile("^[6-9]\\d{9}$");

    @Value("${attendance.sms.msg91.authkey:}")
    private String authKey;

    @Value("${attendance.sms.msg91.sender:SMSIND}")
    private String sender;

    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    public boolean sendOtp(String mobile, String otp) {
        if (authKey == null || authKey.isBlank()) {
            log.warn("MSG91 auth key not configured. OTP not sent.");
            return false;
        }
        String normalizedMobile = normalizeMobile(mobile);
        if (normalizedMobile == null) {
            log.warn("Invalid mobile number: {}", mobile);
            return false;
        }
        try {
            String message = "Your Campus Intellect attendance OTP is " + otp + ". Valid for 5 minutes.";
            String url = String.format("%s?authkey=%s&mobile=%s&message=%s&sender=%s&otp=%s",
                    MSG91_URL,
                    URLEncoder.encode(authKey, StandardCharsets.UTF_8),
                    URLEncoder.encode(normalizedMobile, StandardCharsets.UTF_8),
                    URLEncoder.encode(message, StandardCharsets.UTF_8),
                    URLEncoder.encode(sender, StandardCharsets.UTF_8),
                    URLEncoder.encode(otp, StandardCharsets.UTF_8));
            String response = restTemplate.getForObject(URI.create(url), String.class);
            log.info("MSG91 SMS sent to {}: {}", normalizedMobile, response);
            return response != null && response.contains("success");
        } catch (Exception e) {
            log.error("Failed to send SMS via MSG91: {}", e.getMessage(), e);
            return false;
        }
    }

    /** Normalize to international format: 91 + 10 digits for India */
    private String normalizeMobile(String mobile) {
        if (mobile == null) return null;
        String clean = mobile.replaceAll("[^0-9]", "");
        if (clean.length() == 10 && INDIAN_10_DIGIT.matcher(clean).matches()) {
            return "91" + clean;
        }
        if (clean.length() == 12 && clean.startsWith("91")) {
            return clean;
        }
        return clean.length() >= 10 ? clean : null;
    }
}
