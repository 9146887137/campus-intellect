package com.smartcampus.campusIntellect.dto;

import com.smartcampus.campusIntellect.model.Institution;
import com.smartcampus.campusIntellect.model.User;
import lombok.Data;

@Data
public class InstitutionRegistrationResponse {
    private Institution institution;
    private User superAdmin;
    private String message;
}
