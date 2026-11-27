package com.smartcampus.campusIntellect.service.impl;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.Base64;
import java.util.Collections;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.auth.oauth2.UserCredentials;
import com.smartcampus.campusIntellect.dto.EmergencySupportEmailParams;
import com.smartcampus.campusIntellect.dto.EventPublishedEmailParams;
import com.smartcampus.campusIntellect.dto.InstituteNotificationWrapper;
import com.smartcampus.campusIntellect.dto.InstitutionConfigNotificationWrapper;
import com.smartcampus.campusIntellect.dto.OverdueFeeEmailParams;
import com.smartcampus.campusIntellect.constants.NotificationTemplatePathConstants;
import com.smartcampus.campusIntellect.enums.ConfigType;
import com.smartcampus.campusIntellect.exception.generic.BusinessException;
import com.smartcampus.campusIntellect.service.NotificationIntegrationService;


/**
 * Service for sending notification emails using Gmail API and HTML templates.
 */
@Service
// @Slf4j
public class NotificationIntegrationServiceImpl implements NotificationIntegrationService {

    private static final String INSIDE_CLASS_METHOD = "Inside @class InstitutionServiceImpl @method :{}";
    private static final String GMAIL_SEND_URL = "https://gmail.googleapis.com/gmail/v1/users/me/messages/send";
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(NotificationIntegrationServiceImpl.class);

    @Value("${gmail.client.id:}")
    private String gmailClientId;

    @Value("${gmail.client.secret:}")
    private String gmailClientSecret;

    @Value("${gmail.access.token:}")
    private String gmailAccessToken;

    @Value("${gmail.refresh.token:}")
    private String gmailRefreshToken;

    @Value("${gmail.from.email:}")
    private String gmailFromEmail;

    @Value("${gmail.from.name:Campus Intellect}")
    private String gmailFromName;

    @Value("${NOTIFICATION_API_KEY:}")
    private String sendGridApiKey;

    @Value("${NOTIFICATION_FROM_EMAIL:}")
    private String sendGridFromEmail;

    @Value("${NOTIFICATION_FROM_NAME:Campus Intellect}")
    private String sendGridFromName;

    private static final String SENDGRID_URL = "https://api.sendgrid.com/v3/mail/send";

    // You can set these as static or configurable as needed
    private static final String DEFAULT_LOGO_URL = "https://campus-intellect.s3.amazonaws.com/logo.png";
    private static final String DEFAULT_BANNER_URL = "https://campus-intellect.s3.amazonaws.com/banner.png";
    private static final String DEFAULT_DASHBOARD_LINK = "https://campusintellect.com/login";

    @Override
    public void sendEmailNotificationToInstitute(InstituteNotificationWrapper params) {
        log.info(INSIDE_CLASS_METHOD, "sendEmailNotificationToInstitute");
        try {
            String principalEmail = params.getPrincipalemail();
            String instituteEmail = params.getInstituteEmail();
            Long contactPhoneLong = params.getContactNumber();
            String subject= params.getMailSubject();
            String contactPhone = contactPhoneLong != null ? contactPhoneLong.toString() : null;

            log.info("Notification params - InstituteName: {}, InstituteCode: {}, InstituteEmail: {}, PrincipalEmail: {}, ContactPhone: {} subject:{}",
                    params.getInstituteName(), params.getInstituteCode(), instituteEmail, principalEmail, contactPhone,subject);

            String template = loadTemplateFromClasspath(params.getTemplatePath());
            log.info("Loading email template from path: {}", template);

            log.info("Rendering email template with provided parameters.");
            String renderedBody = renderTemplateWithAlignment(template, params);

            String emailTo = null;
            if (instituteEmail != null && !instituteEmail.isBlank()) {
                emailTo = instituteEmail;
                log.info("Institute email found. Will send notification to: {}", emailTo);
            } else if (principalEmail != null && !principalEmail.isBlank()) {
                emailTo = principalEmail;
                log.info("Institute email not found. Fallback to principal email: {}", emailTo);
            } else {
                log.info("No institute or principal email found.");
            }

            if (emailTo != null) {
                log.info("Attempting to send email via Gmail API to: {} with subject: {}", emailTo, subject);
                sendEmailViaGmailApi(emailTo, subject, renderedBody);
                log.info("Email sent successfully to: {}", emailTo);
            } else if (contactPhone != null && !contactPhone.isBlank()) {
                String smsPreview = String.format(
                        "[Campus-Intellect] Registration successful for %s. Code: %s.",
                        params.getInstituteName() != null ? params.getInstituteName() : "",
                        params.getInstituteCode() != null ? params.getInstituteCode() : ""
                );
                log.info("Prepared SMS to: {} | message: {}", contactPhone, smsPreview);
            } else {
                log.warn("No email or phone provided. Skipping notification.");
            }
        } catch (Exception e) {
            log.error("Failed to send notification: {}", e.getMessage(), e);
            throw new BusinessException("Failed to send notification to " + params.getInstituteEmail());
        }
    }

    @Override
    public void sendOverdueFeeReminderEmail(OverdueFeeEmailParams params) {
        log.info(INSIDE_CLASS_METHOD, "sendOverdueFeeReminderEmail");
        try {
            String toEmail = params.getToEmail();
            if (toEmail == null || toEmail.isBlank()) {
                log.warn("No recipient email for overdue fee reminder. Skipping.");
                return;
            }
            if (!isGmailConfigured()) {
                log.warn("Gmail not configured (missing client id/secret/refresh token). Skipping overdue fee email.");
                return;
            }
            String template = loadTemplateFromClasspath(NotificationTemplatePathConstants.OVERDUE_FEE_REMINDER_EMAIL_TEMPLATE);
            if (template == null || template.isEmpty()) {
                log.error("Overdue fee reminder template not found");
                return;
            }
            String renderedBody = renderOverdueFeeTemplate(template, params);
            String subject = "Overdue Fee Reminder - Action Required | Campus Intellect";
            log.info("Sending overdue fee reminder to: {} for student: {}", toEmail, params.getStudentName());
            sendEmailViaGmailApi(toEmail, subject, renderedBody);
            log.info("Overdue fee reminder email sent successfully to: {}", toEmail);
        } catch (Exception e) {
            log.warn("Failed to send overdue fee reminder email (in-app notification still delivered): {} - {}", e.getClass().getSimpleName(), e.getMessage());
        }
    }

    @Override
    public void sendPasswordResetEmail(String toEmail, String recipientName, String temporaryPassword) {
        if (toEmail == null || toEmail.isBlank()) {
            log.warn("No recipient email for password reset. Skipping.");
            return;
        }
        String body = buildPasswordResetEmailBody(recipientName != null ? recipientName : "User", temporaryPassword);
        String subject = "Your Password Reset - Campus Intellect";
        boolean sent = false;
        if (isGmailConfigured()) {
            try {
                sendEmailViaGmailApi(toEmail, subject, body);
                log.info("Password reset email sent successfully via Gmail to: {}", toEmail);
                sent = true;
            } catch (Exception e) {
                log.warn("Gmail failed for password reset email, trying SendGrid fallback: {} - {}", e.getClass().getSimpleName(), e.getMessage());
            }
        }
        if (!sent && isSendGridConfigured()) {
            try {
                sendEmailViaSendGrid(toEmail, subject, body);
                log.info("Password reset email sent successfully via SendGrid to: {}", toEmail);
            } catch (Exception e) {
                log.warn("Failed to send password reset email (Gmail and SendGrid): {} - {}", e.getClass().getSimpleName(), e.getMessage());
            }
        } else if (!sent) {
            log.warn("Neither Gmail nor SendGrid configured. Skipping password reset email.");
        }
    }

    private boolean isSendGridConfigured() {
        return sendGridApiKey != null && !sendGridApiKey.isBlank()
                && sendGridFromEmail != null && !sendGridFromEmail.isBlank();
    }

    private void sendEmailViaSendGrid(String to, String subject, String htmlBody) throws Exception {
        String fromEmail = sendGridFromEmail != null && !sendGridFromEmail.isBlank() ? sendGridFromEmail : "noreply@campusintellect.com";
        String fromName = sendGridFromName != null ? sendGridFromName : "Campus Intellect";
        String payload = "{\"personalizations\":[{\"to\":[{\"email\":\"" + escapeJson(to) + "\"}]}],"
                + "\"from\":{\"email\":\"" + escapeJson(fromEmail) + "\",\"name\":\"" + escapeJson(fromName) + "\"},"
                + "\"subject\":\"" + escapeJson(subject) + "\","
                + "\"content\":[{\"type\":\"text/html\",\"value\":\"" + escapeJson(htmlBody) + "\"}]}";

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(SENDGRID_URL))
                .header("Authorization", "Bearer " + sendGridApiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() >= 400) {
            throw new BusinessException("SendGrid API " + response.statusCode() + ": " + response.body());
        }
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
    }

    @Override
    public void sendEventPublishedEmail(EventPublishedEmailParams params) {
        log.info(INSIDE_CLASS_METHOD, "sendEventPublishedEmail");
        try {
            String toEmail = params.getToEmail();
            if (toEmail == null || toEmail.isBlank()) {
                log.warn("No recipient email for event published. Skipping.");
                return;
            }
            if (!isGmailConfigured()) {
                log.warn("Gmail not configured. Skipping event published email.");
                return;
            }
            String body = buildEventPublishedEmailBody(params);
            String subject = "New Event: " + (params.getEventTitle() != null ? params.getEventTitle() : "Institute Event") + " | Campus Intellect";
            log.info("Sending event published email to: {} for student: {}", toEmail, params.getStudentName());
            sendEmailViaGmailApi(toEmail, subject, body);
            log.info("Event published email sent successfully to: {}", toEmail);
        } catch (Exception e) {
            log.warn("Failed to send event published email: {} - {}", e.getClass().getSimpleName(), e.getMessage());
        }
    }

    private String buildEventPublishedEmailBody(EventPublishedEmailParams params) {
        String name = params.getStudentName() != null && !params.getStudentName().isBlank() ? params.getStudentName() : "Student";
        String title = params.getEventTitle() != null ? params.getEventTitle() : "Institute Event";
        String date = params.getEventDate() != null ? params.getEventDate() : "—";
        String time = params.getEventTime() != null ? params.getEventTime() : "—";
        String loc = params.getLocation() != null ? params.getLocation() : "—";
        String inst = params.getInstitutionName() != null ? params.getInstitutionName() : "Campus Intellect";
        String link = params.getDashboardLink() != null && !params.getDashboardLink().isBlank() ? params.getDashboardLink() : DEFAULT_DASHBOARD_LINK;
        return "<div style='font-family:Arial,sans-serif;max-width:600px;margin:0 auto;'>"
            + "<h2 style='color:#9564eb;'>New Event Published - Campus Intellect</h2>"
            + "<p>Hello " + escapeHtml(name) + ",</p>"
            + "<p>A new event has been published by " + escapeHtml(inst) + ".</p>"
            + "<p><strong>Event:</strong> " + escapeHtml(title) + "</p>"
            + "<p><strong>Date:</strong> " + escapeHtml(date) + " &nbsp;|&nbsp; <strong>Time:</strong> " + escapeHtml(time) + "</p>"
            + "<p><strong>Location:</strong> " + escapeHtml(loc) + "</p>"
            + "<p><a href='" + escapeHtml(link) + "' style='background:#7c3aed;color:white;padding:10px 20px;text-decoration:none;border-radius:6px;display:inline-block;'>View in Dashboard</a></p>"
            + "<p>Best regards,<br/>Campus Intellect Team</p></div>";
    }

    private String buildPasswordResetEmailBody(String recipientName, String temporaryPassword) {
        String loginLink = DEFAULT_DASHBOARD_LINK;
        return "<!DOCTYPE html><html><head><meta charset='UTF-8'></head><body style='margin:0;padding:0;'>"
            + "<div style='font-family:Arial,sans-serif;max-width:600px;margin:0 auto;padding:20px;'>"
            + "<h2 style='color:#9564eb;margin-top:0;'>Password Reset - Campus Intellect</h2>"
            + "<p>Hello " + escapeHtml(recipientName) + ",</p>"
            + "<p>We received a request to reset your password. Your temporary password is:</p>"
            + "<p style='background:#f3f4f6;padding:14px;font-family:monospace;font-size:18px;letter-spacing:2px;border-radius:6px;'>" + escapeHtml(temporaryPassword) + "</p>"
            + "<p><a href='" + escapeHtml(loginLink) + "' style='background:#7c3aed;color:white!important;padding:12px 24px;text-decoration:none;border-radius:6px;display:inline-block;font-weight:bold;'>Login to Campus Intellect</a></p>"
            + "<p>Use the temporary password above to sign in, then change it in your profile settings.</p>"
            + "<p style='color:#6b7280;font-size:14px;'>If you did not request this, you can safely ignore this email. Your password will remain unchanged.</p>"
            + "<hr style='border:none;border-top:1px solid #e5e7eb;margin:24px 0;'/>"
            + "<p style='color:#9ca3af;font-size:12px;'>This is an automated message from Campus Intellect. Please do not reply.</p>"
            + "</div></body></html>";
    }

    @Override
    public void sendEmergencySupportEmail(EmergencySupportEmailParams params) {
        log.info(INSIDE_CLASS_METHOD, "sendEmergencySupportEmail");
        try {
            String toEmail = params.getToEmail();
            if (toEmail == null || toEmail.isBlank()) {
                log.warn("No recipient email for emergency support. Skipping.");
                return;
            }
            if (!isGmailConfigured()) {
                log.warn("Gmail not configured. Skipping emergency support email.");
                return;
            }
            String template = loadTemplateFromClasspath(NotificationTemplatePathConstants.EMERGENCY_SUPPORT_EMAIL_TEMPLATE);
            if (template == null || template.isEmpty()) {
                log.error("Emergency support template not found");
                return;
            }
            String renderedBody = renderEmergencySupportTemplate(template, params);
            String subject = "URGENT: Emergency Support Request - " + (params.getStudentName() != null ? params.getStudentName() : "Student") + " | Campus Intellect";
            log.info("Sending emergency support alert to: {}", toEmail);
            sendEmailViaGmailApi(toEmail, subject, renderedBody);
            log.info("Emergency support email sent successfully to: {}", toEmail);
        } catch (Exception e) {
            log.warn("Failed to send emergency support email: {} - {}", e.getClass().getSimpleName(), e.getMessage());
        }
    }

    private String renderEmergencySupportTemplate(String template, EmergencySupportEmailParams params) {
        String rendered = template;
        rendered = rendered.replace("{{logoUrl}}", DEFAULT_LOGO_URL);
        rendered = rendered.replace("{{recipientName}}", escapeHtml(params.getRecipientName() != null ? params.getRecipientName() : ""));
        rendered = rendered.replace("{{recipientRole}}", escapeHtml(params.getRecipientRole() != null ? params.getRecipientRole() : ""));
        rendered = rendered.replace("{{studentName}}", escapeHtml(params.getStudentName() != null ? params.getStudentName() : ""));
        rendered = rendered.replace("{{studentId}}", escapeHtml(params.getStudentId() != null ? params.getStudentId() : ""));
        rendered = rendered.replace("{{departmentName}}", escapeHtml(params.getDepartmentName() != null ? params.getDepartmentName() : "—"));
        rendered = rendered.replace("{{className}}", escapeHtml(params.getClassName() != null ? params.getClassName() : "—"));
        rendered = rendered.replace("{{title}}", escapeHtml(params.getTitle() != null ? params.getTitle() : ""));
        rendered = rendered.replace("{{description}}", escapeHtml(params.getDescription() != null ? params.getDescription() : "—"));
        rendered = rendered.replace("{{emergencyType}}", escapeHtml(params.getEmergencyType() != null ? params.getEmergencyType() : "—"));
        rendered = rendered.replace("{{priority}}", escapeHtml(params.getPriority() != null ? params.getPriority() : "—"));
        rendered = rendered.replace("{{locationAddress}}", escapeHtml(params.getLocationAddress() != null ? params.getLocationAddress() : "—"));
        String mapLink = params.getMapLink();
        rendered = rendered.replace("{{mapLink}}", mapLink != null && !mapLink.isBlank() ? mapLink : DEFAULT_DASHBOARD_LINK);
        rendered = rendered.replace("{{institutionName}}", escapeHtml(params.getInstitutionName() != null ? params.getInstitutionName() : "Campus Intellect"));
        rendered = rendered.replace("{{dashboardLink}}", params.getDashboardLink() != null ? params.getDashboardLink() : DEFAULT_DASHBOARD_LINK);
        return rendered.replaceAll("\\{\\{[^}]+\\}\\}", "");
    }

    private boolean isGmailConfigured() {
        return gmailClientId != null && !gmailClientId.isBlank()
                && gmailClientSecret != null && !gmailClientSecret.isBlank()
                && gmailRefreshToken != null && !gmailRefreshToken.isBlank();
    }

    private String renderOverdueFeeTemplate(String template, OverdueFeeEmailParams params) {
        String rendered = template;
        rendered = rendered.replace("{{logoUrl}}", DEFAULT_LOGO_URL);
        rendered = rendered.replace("{{studentName}}", escapeHtml(params.getStudentName() != null ? params.getStudentName() : "Student"));
        rendered = rendered.replace("{{feeType}}", escapeHtml(params.getFeeType() != null ? params.getFeeType() : "Fee"));
        rendered = rendered.replace("{{feeName}}", escapeHtml(params.getFeeName() != null ? params.getFeeName() : "—"));
        rendered = rendered.replace("{{dueAmount}}", escapeHtml(params.getDueAmount() != null ? params.getDueAmount() : "N/A"));
        rendered = rendered.replace("{{dueDate}}", escapeHtml(params.getDueDate() != null ? params.getDueDate() : "—"));
        rendered = rendered.replace("{{daysOverdue}}", escapeHtml(params.getDaysOverdue() != null ? params.getDaysOverdue() : "—"));
        rendered = rendered.replace("{{institutionName}}", escapeHtml(params.getInstitutionName() != null ? params.getInstitutionName() : "Campus Intellect"));
        rendered = rendered.replace("{{dashboardLink}}", params.getDashboardLink() != null ? params.getDashboardLink() : DEFAULT_DASHBOARD_LINK);
        return rendered.replaceAll("\\{\\{[^}]+\\}\\}", "");
    }

    @Override
    public void sendInstitutionConfigEmailNotificationToDepartments(InstitutionConfigNotificationWrapper params){
        log.info(INSIDE_CLASS_METHOD, "sendInstitutionConfigEmailNotificationToDepartments");
        try {
            String templatePath=params.getTemplatePath();
            String email=params.getEmail();
            String subject=params.getSubject();
            log.info("templatePath:{},email:{},subject:{}", templatePath,email,subject);

            String path=loadTemplateFromClasspath(templatePath);
            if(path==null){
                throw new BusinessException("Notification Template Not found");
            }
            String renderedBody=renderTemplateForInstitutionConfig(path, params);
            log.info("renderedBody:{}", renderedBody);
            sendEmailViaGmailApi(email, subject, renderedBody);
            log.info("Notification sent successfully !");
        } catch (Exception e) {
            log.error("Failed to send notification: {}", e.getMessage(), e);
            throw new BusinessException("Failed to send notification to " + params.getEmail());
        }

    }

    private String renderTemplateForInstitutionConfig(String template,InstitutionConfigNotificationWrapper params){
        try {
            String rendered = template;
            return renderedTemplateForInstitutionConfig(params, rendered);
            
        } catch (Exception e) {
            log.error("failed to renderTemplateForInstitutionConfig : {}", e.getMessage());
            throw new BusinessException("failed to renderTemplateForInstitutionConfig");
        }
    }

    private String renderedTemplateForInstitutionConfig(InstitutionConfigNotificationWrapper params,String rendered){
        String title=params.getTitle();
        String description=params.getDescription();
        String institutionName=params.getInstitutionName();
        LocalDate validFrom=params.getValidFrom();
        LocalDate validTill=params.getValidTill();
        String confiType=params.getConfigType();

        if(confiType.equals(ConfigType.ANNUAL_CALENDAR.toString())){
            rendered = rendered.replace("{{instituteName}}", escapeHtml(institutionName));
            rendered = rendered.replace("{{academicYear}}", escapeHtml("2025-26"));
            rendered = rendered.replace("{{validFrom}}", "<span style=\"font-weight:600;\">" + escapeHtml(validFrom.toString()) + "</span>");
            rendered = rendered.replace("{{validTill}}", "<span style=\"font-weight:600;\">" + escapeHtml(validTill.toString()) + "</span>");
            rendered = rendered.replace("{{dashboardLink}}", escapeHtml("www.campus-intellect.edu"));
        }else if(confiType.equals(ConfigType.EVENT_NOTICE.toString())){
            rendered = rendered.replace("{{instituteName}}", escapeHtml(institutionName));
            rendered = rendered.replace("{{title}}", escapeHtml(title));
             rendered = rendered.replace("{{description}}", escapeHtml(description));
            rendered = rendered.replace("{{validFrom}}", "<span style=\"font-weight:600;\">" + escapeHtml(validFrom.toString()) + "</span>");
            rendered = rendered.replace("{{validTill}}", "<span style=\"font-weight:600;\">" + escapeHtml(validTill.toString()) + "</span>");

        }else if(confiType.equals(ConfigType.HOLIDAY_NOTICE.toString())){
            rendered = rendered.replace("{{instituteName}}", escapeHtml(institutionName));
            rendered = rendered.replace("{{title}}", escapeHtml(title));
             rendered = rendered.replace("{{description}}", escapeHtml(description));
            rendered = rendered.replace("{{validFrom}}", "<span style=\"font-weight:600;\">" + escapeHtml(validFrom.toString()) + "</span>");
            rendered = rendered.replace("{{validTill}}", "<span style=\"font-weight:600;\">" + escapeHtml(validTill.toString()) + "</span>");
        }else if(confiType.equals(ConfigType.INSTITUTE_ACTIVITY.toString())){
            rendered = rendered.replace("{{instituteName}}", escapeHtml(institutionName));
            rendered = rendered.replace("{{description}}", escapeHtml(description));
            rendered = rendered.replace("{{validFrom}}", "<span style=\"font-weight:600;\">" + escapeHtml(validFrom.toString()) + "</span>");
            rendered = rendered.replace("{{validTill}}", "<span style=\"font-weight:600;\">" + escapeHtml(validTill.toString()) + "</span>");
            
        }else if(confiType.equals(ConfigType.SEMESTER_TIMETABLE.toString())){
            rendered = rendered.replace("{{instituteName}}", escapeHtml(institutionName));
            rendered = rendered.replace("{{semesterName}}", escapeHtml(title));
            rendered = rendered.replace("{{validFrom}}", "<span style=\"font-weight:600;\">" + escapeHtml(validFrom.toString()) + "</span>");
            rendered = rendered.replace("{{validTill}}", "<span style=\"font-weight:600;\">" + escapeHtml(validTill.toString()) + "</span>");
        }
        return rendered;
    }

    /**
     * Sends an email using the Gmail API and OAuth2 credentials.
     */
    private void sendEmailViaGmailApi(String to, String subject, String htmlBody) {
        try {
            String rawEmail = buildRawEmail(to, subject, htmlBody);
            byte[] rawBytes = rawEmail.getBytes(StandardCharsets.UTF_8);
            String encodedEmail = Base64.getUrlEncoder().withoutPadding().encodeToString(rawBytes);
            String jsonPayload = "{\"raw\":\"" + encodedEmail + "\"}";

            String accessToken = getValidAccessToken();
            if (accessToken == null || accessToken.isBlank()) {
                throw new BusinessException("Failed to obtain Gmail access token. Check refresh token and OAuth credentials.");
            }

            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(GMAIL_SEND_URL))
                    .header("Authorization", "Bearer " + accessToken)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            log.info("Gmail API response status: {}", response.statusCode());
            if (response.statusCode() >= 400) {
                String errBody = response.body();
                log.error("Gmail API error {}: {}", response.statusCode(), errBody);
                throw new BusinessException("Gmail API " + response.statusCode() + ": " + (errBody != null ? errBody.substring(0, Math.min(200, errBody.length())) : ""));
            }
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Email Gmail API send failed: {} - {}", ex.getClass().getSimpleName(), ex.getMessage(), ex);
            throw new BusinessException("Gmail API error: " + ex.getMessage());
        }
    }

    private static final DateTimeFormatter RFC5322_DATE = new DateTimeFormatterBuilder()
            .appendPattern("EEE, dd MMM yyyy HH:mm:ss ")
            .appendOffset("+HHMM", "+0000")
            .toFormatter(Locale.US);

    private String buildRawEmail(String to, String subject, String htmlBody) {
        String fromEmail = (gmailFromEmail != null && !gmailFromEmail.isBlank()) ? gmailFromEmail : "noreply@gmail.com";
        String fromName = (gmailFromName != null && !gmailFromName.isBlank()) ? gmailFromName : "Campus Intellect";
        String messageId = "<" + java.util.UUID.randomUUID().toString().replace("-", "") + "@campusintellect.com>";
        String date = java.time.Instant.now().atOffset(ZoneOffset.UTC).format(RFC5322_DATE);

        StringBuilder sb = new StringBuilder();
        sb.append("From: ").append(fromName).append(" <").append(fromEmail).append(">\r\n");
        sb.append("To: ").append(to).append("\r\n");
        sb.append("Subject: ").append(subject).append("\r\n");
        sb.append("Date: ").append(date).append("\r\n");
        sb.append("Message-ID: ").append(messageId).append("\r\n");
        sb.append("X-Mailer: Campus-Intellect\r\n");
        sb.append("Content-Type: text/html; charset=UTF-8\r\n");
        sb.append("MIME-Version: 1.0\r\n");
        sb.append("\r\n");
        sb.append(htmlBody);
        return sb.toString();
    }

    private String loadTemplateFromClasspath(String path) throws IOException {
        try (InputStream inputStream = getClass().getResourceAsStream(path)) {
            if (inputStream == null) {
                log.warn("Template not found at {}. Returning empty template.", path);
                return "";
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append('\n');
                }
                return sb.toString();
            }
        }
    }

    /**
     * Render the registration-success.html template with proper alignment and all details.
     * This method replaces all placeholders with actual values and ensures text alignment
     * by using <div> and <span> with inline styles if needed.
     */
    private String renderTemplateWithAlignment(String template, InstituteNotificationWrapper params) {
        if (template == null || template.isEmpty()) {
            return "";
        }

        String instituteName = params.getInstituteName() != null ? params.getInstituteName() : "";
        String instituteCode = params.getInstituteCode() != null ? params.getInstituteCode() : "";
        String address = params.getAddress() != null ? params.getAddress() : "";
        String contactPerson = params.getPrincipalemail() != null ? params.getPrincipalemail() : "";
        String contactEmail = params.getInstituteEmail() != null ? params.getInstituteEmail() : "";
        String contactPhone = params.getContactNumber() != null ? params.getContactNumber().toString() : "";
        String registrationDate = LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy"));
        String dashboardLink = DEFAULT_DASHBOARD_LINK;
        String logoUrl = DEFAULT_LOGO_URL;
        String bannerUrl = DEFAULT_BANNER_URL;

        // Try to split address into line1, city, state, pincode if possible
        String addressLine1 = "";
        String city = "";
        String state = "";
        String pincode = "";
        // Try to parse address if it is in a known format, else fallback
        if (address != null && !address.isBlank()) {
            // Example: "123 Main St, Springfield, IL - 62704"
            String[] parts = address.split(",");
            if (parts.length >= 3) {
                addressLine1 = parts[0].trim();
                city = parts[1].trim();
                String[] statePin = parts[2].split("-");
                if (statePin.length == 2) {
                    state = statePin[0].trim();
                    pincode = statePin[1].trim();
                } else {
                    state = parts[2].trim();
                }
            } else if (parts.length == 2) {
                addressLine1 = parts[0].trim();
                city = parts[1].trim();
            } else {
                addressLine1 = address;
            }
        }

        // Replace all placeholders in the template
        String rendered = template;
        rendered = rendered.replace("{{instituteName}}", "<span style=\"font-weight:600;\">" + escapeHtml(instituteName) + "</span>");
        rendered = rendered.replace("{{instituteCode}}", "<span style=\"font-weight:600; letter-spacing:1px;\">" + escapeHtml(instituteCode) + "</span>");
        rendered = rendered.replace("{{address}}", escapeHtml(address));
        rendered = rendered.replace("{{addressLine1}}", escapeHtml(addressLine1));
        rendered = rendered.replace("{{city}}", escapeHtml(city));
        rendered = rendered.replace("{{state}}", escapeHtml(state));
        rendered = rendered.replace("{{pincode}}", escapeHtml(pincode));
        rendered = rendered.replace("{{contactPerson}}", "<span style=\"font-weight:600;\">" + escapeHtml(contactPerson) + "</span>");
        rendered = rendered.replace("{{contactEmail}}", "<span style=\"color:#2563eb;\">" + escapeHtml(contactEmail) + "</span>");
        rendered = rendered.replace("{{contactPhone}}", "<span style=\"font-family:monospace;\">" + escapeHtml(contactPhone) + "</span>");
        rendered = rendered.replace("{{contact}}", escapeHtml(contactPhone));
        rendered = rendered.replace("{{contactNumber}}", escapeHtml(contactPhone));
        rendered = rendered.replace("{{instituteEmail}}", escapeHtml(contactEmail));
        rendered = rendered.replace("{{principalemail}}", escapeHtml(contactPerson));
        rendered = rendered.replace("{{registrationDate}}", "<span style=\"font-weight:600;\">" + escapeHtml(registrationDate) + "</span>");
        rendered = rendered.replace("{{dashboardLink}}", dashboardLink);
        rendered = rendered.replace("{{logoUrl}}", logoUrl);
        rendered = rendered.replace("{{bannerUrl}}", bannerUrl);

        // Remove any unreplaced placeholders
        rendered = rendered.replaceAll("\\{\\{[^}]+\\}\\}", "");

        return rendered;
    }

    /**
     * Escape HTML special characters to prevent breaking the template.
     */
    private String escapeHtml(String input) {
        if (input == null) return "";
        return input.replace("&", "&amp;")
                    .replace("<", "&lt;")
                    .replace(">", "&gt;")
                    .replace("\"", "&quot;")
                    .replace("'", "&#39;");
    }

    private String getValidAccessToken() {
        try {
            GoogleAuthConfig config = new GoogleAuthConfig(
                gmailClientId,
                gmailClientSecret,
                gmailAccessToken,
                gmailRefreshToken,
                new String[]{"https://mail.google.com/"}
            );
            return GoogleOAuthUtil.getValidAccessToken(config);
        } catch (Exception e) {
            log.error("Failed to get valid Gmail access token: {}", e.getMessage(), e);
            throw new BusinessException("Failed to get valid Gmail access token");
        }
    }

    /**
     * Minimal config class for Gmail OAuth2 (replace with your actual implementation).
     */
    static class GoogleAuthConfig {
        private final String clientId;
        private final String clientSecret;
        private final String accessToken;
        private final String refreshToken;
        private final String[] scopes;

        public GoogleAuthConfig(String clientId, String clientSecret, String accessToken, String refreshToken, String[] scopes) {
            this.clientId = clientId;
            this.clientSecret = clientSecret;
            this.accessToken = accessToken;
            this.refreshToken = refreshToken;
            this.scopes = scopes;
        }

        public String getClientId() { return clientId; }
        public String getClientSecret() { return clientSecret; }
        public String getAccessToken() { return accessToken; }
        public String getRefreshToken() { return refreshToken; }
        public String[] getScopes() { return scopes; }
        public boolean hasValidCredentials() {
            return clientId != null && clientSecret != null && refreshToken != null;
        }
        public boolean isOAuth2User() { return true; }
        public boolean isServiceAccount() { return false; }
    }

    /**
     * Minimal utility for Gmail OAuth2 (replace with your actual implementation).
     */
    static class GoogleOAuthUtil {
        public static String getValidAccessToken(GoogleAuthConfig config) throws IOException {
            if (!config.hasValidCredentials()) {
                throw new IOException("No valid authentication credentials provided");
            }
            return refreshOAuth2AccessToken(config);
        }
    }



    private static String refreshOAuth2AccessToken(GoogleAuthConfig config) throws IOException {
        try {
            log.info("Refreshing OAuth2 access token with clientId: {}, clientSecret: {}, scopes: {}, refreshToken: {}",
                config.getClientId(),
                config.getClientSecret(),
                config.getScopes(),
                config.getRefreshToken()
            );
            UserCredentials credentials = UserCredentials.newBuilder()
                .setClientId(config.getClientId())
                .setClientSecret(config.getClientSecret())
                .setRefreshToken(config.getRefreshToken())
                .build();

            GoogleCredentials scopedCredentials = credentials.createScoped(
                Collections.singletonList(String.join(" ", config.getScopes()))
            );

            scopedCredentials.refreshIfExpired();
            String newAccessToken = scopedCredentials.getAccessToken().getTokenValue();
            log.debug("newAccessToken:{}",newAccessToken);
            log.debug("Successfully refreshed OAuth2 access token");
            
            return newAccessToken;
            
        } catch (Exception e) {
            log.error("Failed to refresh OAuth2 access token: {}", e.getMessage(), e);
            throw new IOException("Failed to refresh OAuth2 access token", e);
        }
    }
}
