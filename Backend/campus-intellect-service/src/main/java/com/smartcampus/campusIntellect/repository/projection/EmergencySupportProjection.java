package com.smartcampus.campusIntellect.repository.projection;

import java.time.LocalDate;
import java.util.Date;

/**
 * Projection to avoid loading Student entity (and its collections) when mapping EmergencySupport to DTO.
 */
public interface EmergencySupportProjection {
    Long getId();
    String getUniqueId();
    Long getInstitutionId();
    String getInstitutionName();
    Double getInstitutionLatitude();
    Double getInstitutionLongitude();
    Long getStudentId();
    String getStudentFirstName();
    String getStudentLastName();
    String getStudentIdCode();
    Long getStudentUserId();
    String getTitle();
    String getDescription();
    String getEmergencyType();
    String getCategory();
    String getPriority();
    String getStatus();
    Double getLatitude();
    Double getLongitude();
    String getLocationAddress();
    String getMapLink();
    String getCommentText();
    LocalDate getDueDate();
    Date getCreatedTime();
}
