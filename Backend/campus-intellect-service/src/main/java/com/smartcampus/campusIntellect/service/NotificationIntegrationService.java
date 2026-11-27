package com.smartcampus.campusIntellect.service;
import com.smartcampus.campusIntellect.dto.EmergencySupportEmailParams;
import com.smartcampus.campusIntellect.dto.EventPublishedEmailParams;
import com.smartcampus.campusIntellect.dto.InstituteNotificationWrapper;
import com.smartcampus.campusIntellect.dto.InstitutionConfigNotificationWrapper;
import com.smartcampus.campusIntellect.dto.OverdueFeeEmailParams;

public interface NotificationIntegrationService {

    void sendEmailNotificationToInstitute(InstituteNotificationWrapper params);

    void sendInstitutionConfigEmailNotificationToDepartments(InstitutionConfigNotificationWrapper params);

    void sendOverdueFeeReminderEmail(OverdueFeeEmailParams params);

    void sendEmergencySupportEmail(EmergencySupportEmailParams params);

    void sendPasswordResetEmail(String toEmail, String recipientName, String temporaryPassword);

    void sendEventPublishedEmail(EventPublishedEmailParams params);

}
