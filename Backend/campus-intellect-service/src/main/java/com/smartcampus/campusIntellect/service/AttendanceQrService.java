package com.smartcampus.campusIntellect.service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.Base64;

/**
 * Generates and validates daily rotating QR payloads for student attendance.
 * Uses HMAC-SHA256 to sign payloads - only the server can create valid QRs.
 * QR payload format: base64(json) + "." + base64(hmac)
 */
public class AttendanceQrService {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final String PAYLOAD_DELIMITER = ".";

    private final String secretKey;

    public AttendanceQrService(String secretKey) {
        this.secretKey = secretKey != null && !secretKey.isEmpty()
                ? secretKey
                : "CampusIntellectAttendanceQRSecret2025";
    }

    /**
     * Generate daily QR payload for a student.
     * New QR every day - prevents replay attacks.
     */
    public String generateStudentQrPayload(Long studentId, Long institutionId, LocalDate date) {
        String payload = String.format("{\"s\":%d,\"i\":%d,\"d\":\"%s\",\"t\":\"STUDENT\"}",
                studentId, institutionId, date.toString());
        return signPayload(payload);
    }

    /**
     * Generate daily QR payload for a location/session.
     * Students scan this with their mobile to check-in.
     */
    public String generateSessionQrPayload(Long sessionId, Long institutionId, LocalDate date) {
        String payload = String.format("{\"s\":%d,\"i\":%d,\"d\":\"%s\",\"t\":\"SESSION\"}",
                sessionId, institutionId, date.toString());
        return signPayload(payload);
    }

    /**
     * Validate and parse a scanned QR payload.
     * Returns parsed data or null if invalid.
     */
    public QrPayload validateAndParse(String signedPayload) {
        if (signedPayload == null || !signedPayload.contains(PAYLOAD_DELIMITER)) {
            return null;
        }
        int dot = signedPayload.indexOf(PAYLOAD_DELIMITER);
        String payloadB64 = signedPayload.substring(0, dot);
        String signatureB64 = signedPayload.substring(dot + 1);

        try {
            String payload = new String(Base64.getUrlDecoder().decode(payloadB64), StandardCharsets.UTF_8);
            byte[] expectedSig = computeHmac(payload);
            byte[] actualSig = Base64.getUrlDecoder().decode(signatureB64);
            if (actualSig.length != expectedSig.length || !java.security.MessageDigest.isEqual(expectedSig, actualSig)) {
                return null;
            }
            return QrPayload.fromJson(payload);
        } catch (Exception e) {
            return null;
        }
    }

    private String signPayload(String payload) {
        try {
            byte[] payloadBytes = payload.getBytes(StandardCharsets.UTF_8);
            String payloadB64 = Base64.getUrlEncoder().withoutPadding().encodeToString(payloadBytes);
            byte[] hmac = computeHmac(payload);
            String sigB64 = Base64.getUrlEncoder().withoutPadding().encodeToString(hmac);
            return payloadB64 + PAYLOAD_DELIMITER + sigB64;
        } catch (Exception e) {
            throw new RuntimeException("Failed to sign QR payload", e);
        }
    }

    private byte[] computeHmac(String payload) throws NoSuchAlgorithmException, InvalidKeyException {
        Mac mac = Mac.getInstance(HMAC_ALGORITHM);
        mac.init(new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
        return mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
    }

    public static class QrPayload {
        public Long s;  // studentId or sessionId
        public Long i;  // institutionId
        public String d; // date
        public String t; // type: STUDENT or SESSION

        static QrPayload fromJson(String json) {
            try {
                QrPayload p = new QrPayload();
                json = json.trim();
                p.s = extractLong(json, "\"s\":");
                p.i = extractLong(json, "\"i\":");
                p.d = extractString(json, "\"d\":");
                p.t = extractString(json, "\"t\":");
                return (p.s != null && p.i != null && p.d != null) ? p : null;
            } catch (Exception e) {
                return null;
            }
        }

        private static Long extractLong(String json, String key) {
            int i = json.indexOf(key);
            if (i < 0) return null;
            i += key.length();
            int j = json.indexOf(",", i);
            if (j < 0) j = json.indexOf("}", i);
            String num = json.substring(i, j).trim();
            try {
                return Long.parseLong(num);
            } catch (NumberFormatException e) {
                return null;
            }
        }

        private static String extractString(String json, String key) {
            int i = json.indexOf(key);
            if (i < 0) return null;
            i += key.length();
            if (json.charAt(i) == '"') i++;
            int j = json.indexOf("\"", i);
            if (j < 0) return null;
            return json.substring(i, j);
        }
    }
}
